package com.market.view;

import com.market.util.Session;
import com.market.util.ThemeManager;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.*;

public class UserInfoPanel {

    public static void show(Stage owner, javafx.scene.Node anchor, String accent) {
        Stage popup = new Stage();
        popup.initOwner(owner);
        popup.initStyle(StageStyle.TRANSPARENT);
        popup.initModality(Modality.NONE);

        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color:rgba(0,0,0,0.3);");
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) popup.close(); });

        VBox card = new VBox(0);
        card.setMaxWidth(360); card.setMinWidth(360);
        card.setStyle("-fx-background-color:"+ThemeManager.BG2()+";"
                    + "-fx-background-radius:16;"
                    + "-fx-border-color:"+ThemeManager.BORDER()+";"
                    + "-fx-border-radius:16;-fx-border-width:1;"
                    + "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.3),20,0,0,6);");
        card.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        // رأس ملون
        VBox cardHeader = new VBox(14); cardHeader.setPadding(new Insets(28,24,24,24)); cardHeader.setAlignment(Pos.CENTER);
        cardHeader.setStyle("-fx-background-color:"+accent+"18;"
                          + "-fx-background-radius:16 16 0 0;"
                          + "-fx-border-color:"+ThemeManager.BORDER()+";-fx-border-width:0 0 1 0;");

        String name = Session.getName();
        StackPane avatarBig = new StackPane();
        Circle c = new Circle(36); c.setFill(Color.web(accent+"22")); c.setStroke(Color.web(accent)); c.setStrokeWidth(2);
        Label avatarLbl = new Label(name.length()>0?String.valueOf(name.charAt(0)).toUpperCase():"U");
        avatarLbl.setStyle("-fx-text-fill:"+accent+";-fx-font-size:26px;-fx-font-weight:bold;");
        avatarBig.getChildren().addAll(c, avatarLbl);

        Label nameLbl = new Label(name); nameLbl.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-text-fill:"+ThemeManager.TEXT1()+";");
        String roleText = switch(Session.get().role) {
            case "manager"    -> "👨‍💼  مدير السوق";
            case "wholesaler" -> "🏪  تاجر الجملة";
            case "retailer"   -> "🛒  تاجر التجزئة";
            case "driver"     -> "🚚  ناقل البضائع";
            default -> Session.get().role;
        };
        Label roleLbl = new Label(roleText); roleLbl.setStyle("-fx-font-size:13px;-fx-text-fill:"+accent+";-fx-background-color:"+accent+"22;-fx-padding:4 12;-fx-background-radius:20;");
        cardHeader.getChildren().addAll(avatarBig, nameLbl, roleLbl);

        // تفاصيل الحساب
        VBox details = new VBox(0); details.setPadding(new Insets(0));
        String[][] info = {
            {"👤", "اسم المستخدم", Session.get().username},
            {"🏷", "الدور",         roleText},
            {"🔐", "الحساب",        "نشط ●"},
        };
        for (String[] row : info) {
            HBox r = new HBox(12); r.setPadding(new Insets(12,20,12,20)); r.setAlignment(Pos.CENTER_RIGHT);
            r.setStyle("-fx-border-color:"+ThemeManager.BORDER()+";-fx-border-width:0 0 1 0;");
            Label ic = new Label(row[0]); ic.setStyle("-fx-font-size:16px;");
            VBox t = new VBox(2);
            Label lbl = new Label(row[1]); lbl.setStyle("-fx-font-size:12px;-fx-text-fill:"+ThemeManager.TEXT2()+";");
            String valColor = row[2].contains("نشط") ? "#00e5a0" : ThemeManager.TEXT1();
            Label val = new Label(row[2]); val.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:"+valColor+";");
            t.getChildren().addAll(lbl, val); HBox.setHgrow(t, Priority.ALWAYS);
            r.getChildren().addAll(ic, t); details.getChildren().add(r);
        }

        // زر تسجيل الخروج
        Button logoutBtn = new Button("←  تسجيل الخروج");
        logoutBtn.setPrefWidth(Double.MAX_VALUE); logoutBtn.setPrefHeight(44);
        logoutBtn.setStyle("-fx-background-color:#ff6b6b22;-fx-text-fill:#ff6b6b;"
                         + "-fx-font-size:13px;-fx-font-weight:bold;-fx-background-radius:0 0 16 16;"
                         + "-fx-cursor:hand;-fx-border-color:#ff6b6b44;-fx-border-radius:0 0 16 16;-fx-border-width:1 0 0 0;");
        logoutBtn.setOnAction(e -> {
            popup.close();
            Session.clear();
            SelectionView.show();
        });

        card.getChildren().addAll(cardHeader, details, logoutBtn);
        overlay.getChildren().add(card);
        overlay.setAlignment(Pos.CENTER);

        Scene scene = new Scene(overlay, Color.TRANSPARENT);
        popup.setScene(scene);
        popup.setX(owner.getX());
        popup.setY(owner.getY());
        popup.setWidth(owner.getWidth());
        popup.setHeight(owner.getHeight());
        popup.show();
    }
}
