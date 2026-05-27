package com.market.db;

import com.market.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * LocalOrderRepository — CRUD الطلبات في SQLite
 * يحفظ الطلبات مع بنودها في جدولين: orders + order_items
 */
public class LocalOrderRepository {

    private static final Logger log = LoggerFactory.getLogger(LocalOrderRepository.class);

    public List<Order> loadAll() {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT * FROM orders ORDER BY created_at DESC";
        try (Statement st = DatabaseManager.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Order o = mapOrder(rs);
                loadItems(o);
                list.add(o);
            }
        } catch (SQLException e) {
            log.error("loadAll orders failed", e);
        }
        return list;
    }

    public boolean insert(Order o) {
        String sql = """
            INSERT OR REPLACE INTO orders
            (id, retailer_id, retailer_name, wholesaler_id, wholesaler_name,
             status, date, created_at, total_amount, sync_status, updated_at)
            VALUES (?,?,?,?,?,?,?,?,?,?,datetime('now'))
        """;
        Connection conn = DatabaseManager.getConnection();
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, o.id);
                ps.setString(2, o.retailerId);
                ps.setString(3, o.retailerName);
                ps.setString(4, o.wholesalerId);
                ps.setString(5, o.wholesalerName);
                ps.setString(6, o.status);
                ps.setString(7, o.date);
                ps.setString(8, o.createdAt != null ? o.createdAt.toString() : LocalDateTime.now().toString());
                ps.setDouble(9, o.totalAmount);
                ps.setString(10, "pending");
                ps.executeUpdate();
            }
            insertItems(conn, o);
            conn.commit();
            log.debug("Inserted order: {}", o.id);
            return true;
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ex) { /* ignore */ }
            log.error("Insert order failed: {}", o.id, e);
            return false;
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public boolean updateStatus(String orderId, String status) {
        String sql = """
            UPDATE orders SET status=?, sync_status='pending', updated_at=datetime('now')
            WHERE id=?
        """;
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("updateStatus order failed: {}", orderId, e);
            return false;
        }
    }

    public boolean delete(String orderId) {
        // CASCADE يحذف order_items تلقائياً
        String sql = "DELETE FROM orders WHERE id=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setString(1, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Delete order failed: {}", orderId, e);
            return false;
        }
    }

    public List<Order> getPendingSync() {
        List<Order> list = new ArrayList<>();
        try (Statement st = DatabaseManager.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM orders WHERE sync_status IN ('pending','failed')")) {
            while (rs.next()) {
                Order o = mapOrder(rs);
                loadItems(o);
                list.add(o);
            }
        } catch (SQLException e) {
            log.error("getPendingSync orders failed", e);
        }
        return list;
    }

    public void markSynced(String id) {
        exec("UPDATE orders SET sync_status='synced', synced_at=datetime('now') WHERE id=?", id);
    }

    public void markFailed(String id) {
        exec("UPDATE orders SET sync_status='failed' WHERE id=?", id);
    }

    public void upsertFromRemote(Order o) {
        Connection conn = DatabaseManager.getConnection();
        String sql = """
            INSERT OR REPLACE INTO orders
            (id, retailer_id, retailer_name, wholesaler_id, wholesaler_name,
             status, date, created_at, total_amount, sync_status, updated_at, synced_at)
            VALUES (?,?,?,?,?,?,?,?,?,?,datetime('now'),datetime('now'))
        """;
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, o.id);
                ps.setString(2, o.retailerId);
                ps.setString(3, o.retailerName);
                ps.setString(4, o.wholesalerId);
                ps.setString(5, o.wholesalerName);
                ps.setString(6, o.status);
                ps.setString(7, o.date);
                ps.setString(8, o.createdAt != null ? o.createdAt.toString() : "");
                ps.setDouble(9, o.totalAmount);
                ps.setString(10, "synced");
                ps.executeUpdate();
            }
            // حذف البنود القديمة وإعادة إدراجها
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM order_items WHERE order_id=?")) {
                ps.setString(1, o.id);
                ps.executeUpdate();
            }
            insertItems(conn, o);
            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ex) { /* ignore */ }
            log.error("upsertFromRemote order failed: {}", o.id, e);
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    // ── Helpers ───────────────────────────────────────────────

    private void insertItems(Connection conn, Order o) throws SQLException {
        String sql = """
            INSERT INTO order_items
            (order_id, product_id, product_name, product_type, price, quantity, profit_margin, kg_per_box)
            VALUES (?,?,?,?,?,?,?,?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Order.OrderItem it : o.items) {
                ps.setString(1, o.id);
                ps.setString(2, it.productId);
                ps.setString(3, it.productName);
                ps.setString(4, it.productType != null ? it.productType : "");
                ps.setDouble(5, it.price);
                ps.setInt(6, it.quantity);
                ps.setDouble(7, it.profitMargin);
                ps.setInt(8, it.kgPerBox);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void loadItems(Order o) {
        String sql = "SELECT * FROM order_items WHERE order_id=?";
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setString(1, o.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order.OrderItem it = new Order.OrderItem(
                        rs.getString("product_id"),
                        rs.getString("product_name"),
                        rs.getString("product_type"),
                        rs.getDouble("price"),
                        rs.getInt("quantity"),
                        rs.getDouble("profit_margin"),
                        rs.getInt("kg_per_box")
                    );
                    o.items.add(it);
                }
            }
        } catch (SQLException e) {
            log.error("loadItems for order {} failed", o.id, e);
        }
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order o = new Order(
            rs.getString("id"),
            rs.getString("retailer_id"),
            rs.getString("retailer_name"),
            rs.getString("wholesaler_id"),
            rs.getString("wholesaler_name")
        );
        o.status      = rs.getString("status");
        o.date        = rs.getString("date");
        o.totalAmount = rs.getDouble("total_amount");
        String ca = rs.getString("created_at");
        if (ca != null) try { o.createdAt = LocalDateTime.parse(ca); } catch (Exception ignored) {}
        return o;
    }

    private void exec(String sql, String id) {
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(sql)) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("exec failed — {}", id, e);
        }
    }
}
