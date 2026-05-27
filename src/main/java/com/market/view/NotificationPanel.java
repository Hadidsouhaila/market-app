package com.market.view;

import com.market.util.IkonHelper;
import com.market.util.NotificationManager;
import com.market.util.ThemeManager;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.*;
import org.kordamp.ikonli.javafx.FontIcon;

public class NotificationPanel {

    public static void show(Stage owner, javafx.scene.Node anchor, Label badge) {
        Stage popup = new Stage();
        popup.initOwner(owner);
        popup.initStyle(StageStyle.TRANSPARENT);
        popup.initModality(Modality.NONE);

        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color:rgba(0,0,0,0.35);");
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) popup.close(); });

        VBox card = new VBox(0);
        card.setMaxWidth(480); card.setMinWidth(480);
        card.setStyle("-fx-background-color:" + ThemeManager.BG2() + ";"
                    + "-fx-background-radius:16;"
                    + "-fx-border-color:" + ThemeManager.BORDER() + ";"
                    + "-fx-border-radius:16;-fx-border-width:1;"
                    + "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.35),24,0,0,8);");

        // ── رأس ──
        HBox header = new HBox(10);
        header.setPadding(new Insets(18, 20, 18, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-border-color:" + ThemeManager.BORDER() + ";-fx-border-width:0 0 1 0;");
        header.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        FontIcon bellIcon = IkonHelper.bell(18, ThemeManager.TEXT1());
        Label titleText = new Label("  الإشعارات");
        titleText.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-text-fill:" + ThemeManager.TEXT1() + ";");
        HBox titleBox = new HBox(6, bellIcon, titleText);
        titleBox.setAlignment(Pos.CENTER_RIGHT);

        String currentUser0 = com.market.util.Session.get() != null ? com.market.util.Session.get().username : "";
        long unread = NotificationManager.unreadCountForUser(currentUser0);
        Label countBadge = new Label(String.valueOf(unread));
        countBadge.setStyle("-fx-background-color:#ff4444;-fx-text-fill:white;-fx-font-size:12px;"
                          + "-fx-font-weight:bold;-fx-padding:2 6;-fx-background-radius:10;");
        countBadge.setVisible(unread > 0);

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);

        Button closeBtn = new Button();
        closeBtn.setGraphic(IkonHelper.close(14, ThemeManager.TEXT2()));
        closeBtn.setStyle("-fx-background-color:transparent;-fx-cursor:hand;");
        closeBtn.setOnAction(e -> popup.close());
        header.getChildren().addAll(titleBox, countBadge, sp, closeBtn);

        // ── قائمة الإشعارات ──
        VBox list = new VBox(0);
        list.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        String currentUser = currentUser0;
        String currentRole = com.market.util.Session.get() != null ? com.market.util.Session.get().role : "";
        java.util.List<NotificationManager.Notification> allNotifs =
            new java.util.ArrayList<>(NotificationManager.getForUser(currentUser));

        if (allNotifs.isEmpty()) {
            VBox empty = new VBox(8);
            empty.setAlignment(Pos.CENTER);
            empty.setPadding(new Insets(40));
            FontIcon emptyBell = IkonHelper.bell(36, ThemeManager.TEXT2());
            emptyBell.setOpacity(0.3);
            Label emptyTxt = new Label("لا توجد إشعارات");
            emptyTxt.setStyle("-fx-text-fill:" + ThemeManager.TEXT2() + ";-fx-font-size:14px;");
            empty.getChildren().addAll(emptyBell, emptyTxt);
            list.getChildren().add(empty);
        } else {
            for (NotificationManager.Notification n : allNotifs) {
                HBox row = new HBox(14);
                row.setPadding(new Insets(14, 18, 14, 18));
                row.setAlignment(Pos.CENTER_RIGHT);
                row.setStyle("-fx-border-color:" + ThemeManager.BORDER() + ";-fx-border-width:0 0 1 0;"
                           + (!n.read ? "-fx-background-color:" + ThemeManager.BG3() + ";" : ""));

                String color = n.type.equals("success") ? "#00e5a0"
                             : n.type.equals("warning")  ? "#fb923c" : "#4d9fff";
                FontIcon statusIcon;
                if      (n.type.equals("success")) statusIcon = IkonHelper.success(16, color);
                else if (n.type.equals("warning"))  statusIcon = IkonHelper.warning(16, color);
                else                                statusIcon = IkonHelper.info(16, color);

                StackPane iconBox = new StackPane();
                Rectangle ir = new Rectangle(38, 38);
                ir.setArcWidth(10); ir.setArcHeight(10);
                ir.setFill(Color.web(color + "22"));
                iconBox.getChildren().addAll(ir, statusIcon);

                VBox info = new VBox(4); HBox.setHgrow(info, Priority.ALWAYS);
                Label ntitle = new Label(n.title);
                ntitle.setStyle("-fx-text-fill:" + ThemeManager.TEXT1() + ";-fx-font-size:13px;-fx-font-weight:bold;");
                Label nmsg = new Label(n.message);
                nmsg.setStyle("-fx-text-fill:" + ThemeManager.TEXT2() + ";-fx-font-size:12px;");
                nmsg.setWrapText(true);

                FontIcon clockIcon = IkonHelper.time(10, ThemeManager.TEXT2());
                String timeStr = n.date != null ? n.time + "  " + n.date : n.time;
                Label ntime = new Label(" " + timeStr);
                ntime.setStyle("-fx-text-fill:" + ThemeManager.TEXT2() + ";-fx-font-size:11px;");
                HBox timeRow = new HBox(4, clockIcon, ntime);
                timeRow.setAlignment(Pos.CENTER_RIGHT);

                info.getChildren().addAll(ntitle, nmsg, timeRow);

                if (!n.read) {
                    Circle dot = new Circle(4); dot.setFill(Color.web(color));
                    row.getChildren().addAll(iconBox, info, dot);
                } else {
                    row.getChildren().addAll(iconBox, info);
                }

                // التنقل عند الضغط على الإشعار
                String targetPage = n.targetPage;
                if (targetPage != null || (n.title != null && n.title.contains("انضمام"))) {
                    String navTarget = targetPage != null ? targetPage :
                        ("manager".equals(currentRole) ? "join_requests" : null);
                    if (navTarget != null) {
                        row.setCursor(javafx.scene.Cursor.HAND);
                        final String finalTarget = navTarget;
                        row.setOnMouseClicked(ev -> {
                            n.read = true;
                            popup.close();
                            navigateTo(finalTarget, currentRole);
                        });
                        row.setOnMouseEntered(ev ->
                            row.setStyle(row.getStyle() + "-fx-background-color:" + ThemeManager.BG3() + ";"));
                        row.setOnMouseExited(ev -> row.setStyle(
                            "-fx-border-color:" + ThemeManager.BORDER() + ";-fx-border-width:0 0 1 0;" +
                            (!n.read ? "-fx-background-color:" + ThemeManager.BG3() + ";" : "")
                        ));
                    }
                }

                list.getChildren().add(row);
            }
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setMaxHeight(420);
        scroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;");

        // ── أسفل ──
        HBox footer = new HBox(12);
        footer.setPadding(new Insets(14, 18, 14, 18));
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-border-color:" + ThemeManager.BORDER() + ";-fx-border-width:1 0 0 0;");

        FontIcon trashIcon = IkonHelper.trash(13, ThemeManager.TEXT2());
        Label clearLbl = new Label("  حذف الكل");
        clearLbl.setStyle("-fx-text-fill:" + ThemeManager.TEXT2() + ";-fx-font-size:12px;");
        HBox clearContent = new HBox(6, trashIcon, clearLbl);
        clearContent.setAlignment(Pos.CENTER);
        Button clearAll = new Button();
        clearAll.setGraphic(clearContent);
        clearAll.setPrefWidth(180); clearAll.setPrefHeight(38);
        clearAll.setStyle("-fx-background-color:" + ThemeManager.BG3() + ";-fx-background-radius:10;-fx-cursor:hand;");

        FontIcon readIcon = IkonHelper.readAll(13, "#00e5a0");
        Label readLbl = new Label("  قراءة الكل");
        readLbl.setStyle("-fx-text-fill:#00e5a0;-fx-font-size:12px;-fx-font-weight:bold;");
        HBox readContent = new HBox(6, readIcon, readLbl);
        readContent.setAlignment(Pos.CENTER);
        Button readAll = new Button();
        readAll.setGraphic(readContent);
        readAll.setPrefWidth(180); readAll.setPrefHeight(38);
        readAll.setStyle("-fx-background-color:#00e5a022;-fx-background-radius:10;-fx-cursor:hand;"
                       + "-fx-border-color:#00e5a044;-fx-border-radius:10;-fx-border-width:1;");

        clearAll.setOnAction(e -> { NotificationManager.getForUser(currentUser).clear(); badge.setVisible(false); popup.close(); });
        readAll.setOnAction(e  -> { NotificationManager.markAllReadForUser(currentUser); badge.setVisible(false); countBadge.setVisible(false); popup.close(); });
        footer.getChildren().addAll(clearAll, readAll);

        card.getChildren().addAll(header, scroll, footer);
        overlay.getChildren().add(card);
        overlay.setAlignment(Pos.CENTER);

        Scene scene = new Scene(overlay, Color.TRANSPARENT);
        popup.setScene(scene);
        popup.setX(owner.getX());
        popup.setY(owner.getY());
        popup.setWidth(owner.getWidth());
        popup.setHeight(owner.getHeight());
        popup.show();

        NotificationManager.markAllReadForUser(currentUser);
        badge.setVisible(false);
    }

    /** توجيه المستخدم حسب الصفحة المستهدفة والدور */
    private static void navigateTo(String target, String role) {
        switch (target) {
            case "join_requests"  -> { if ("manager".equals(role)) ManagerView.navigateToJoinRequests(); }
            case "orders"         -> { /* يمكن توسيعه لاحقاً */ }
            case "products"       -> { /* يمكن توسيعه لاحقاً */ }
            case "invoices"       -> { /* يمكن توسيعه لاحقاً */ }
            case "shipments"      -> { /* يمكن توسيعه لاحقاً */ }
            default               -> {}
        }
    }
}
