module MailServer {
	requires javafx.controls;
	requires lombok;
	requires com.google.gson;
	requires gson.javatime.serialisers;
	requires javafx.fxml;
	requires jbcrypt;
	requires java.xml;
	requires fontawesomefx;
	requires org.apache.commons.codec;

	opens application to javafx.graphics, javafx.fxml;
	opens model to com.google.gson;

	opens controller to javafx.fxml; // 👈 cho phép FXMLLoader truy cập
	opens controller.LoginAndController to javafx.fxml; 
	opens controller.render to javafx.fxml; 

	exports model;
	exports controller; 
	exports controller.LoginAndController;
	exports controller.Common;
	exports controller.render;
}
