package controller;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

import controller.Common.CommonController;
import controller.SMTP_POP3_Client.GmailPOP3Client;
import controller.SMTP_POP3_Client.GmailSMTPClient;
import controller.render.SendEmailController;
import controller.render.ViewEmailController;
import controller.render.nodeMailReceiveAndSendController;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.util.Duration;
import model.MailMessage;
import model.User;

public class MainController implements Initializable {

	@FXML
	private AnchorPane rootPane;

	@FXML
	private VBox sideMenu;

	private boolean menuVisible = false;

	@FXML
	private ScrollPane scrollPane;

	@FXML
	private VBox vBoxInScroll;

	private User user;

	private List<MailMessage> mailMessages = new ArrayList<MailMessage>();

	@FXML
	private Text greetText;

	private CommonController commonController = new CommonController();

	private GmailPOP3Client pop3Client;
	private GmailSMTPClient smtpClient;

	public void setUser(User user, List<MailMessage> mailMessage) {
		this.user = user;
		this.mailMessages = mailMessage;

		greetText.setText("Xin chào " + user.getEmail());

		System.out.println(mailMessages);

		loadListEmailOfUser();
	}

	@FXML
	void sendEmail(MouseEvent event) throws IOException {
		vBoxInScroll.getChildren().clear();

		FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/component/sendEmail_view.fxml"));
		Node node = loader.load();

		SendEmailController sendEmailController = loader.getController();

		sendEmailController.setUser(user);

		sendEmailController.setcheckCallBackSendResult(check -> {

			vBoxInScroll.getChildren().clear();

			setUser(user, mailMessages);

			Platform.runLater(() -> {
				commonController.alertInfo(AlertType.INFORMATION, "Success", "Gửi email thành công");
			});

		});

		vBoxInScroll.getChildren().add(node);
	}

	@FXML
	void toggleMenu(MouseEvent event) {
		TranslateTransition slide = new TranslateTransition(Duration.millis(250), sideMenu);

		if (!menuVisible) {
			sideMenu.setVisible(true);
			sideMenu.setTranslateX(-150); // vị trí ẩn ngoài khung
			slide.setToX(0); // trượt vào
			slide.play();
			menuVisible = true;
		} else {
			slide.setToX(-150); // trượt ra ngoài
			slide.setOnFinished(e -> sideMenu.setVisible(false));
			slide.play();
			menuVisible = false;
		}
	}

	@FXML
	void logout(MouseEvent event) throws IOException {
		smtpClient.disconnect();
		pop3Client.disconnect();

		System.exit(0);
	}

	@FXML
	void receive(MouseEvent event) throws IOException {
		vBoxInScroll.getChildren().clear();

		if (pop3Client != null) {
			pop3Client.disconnect();
		}
		pop3Client = new GmailPOP3Client();

		pop3Client.authenticate(user.getEmail(), user.getPassword());

		// 📨 Lấy thư mới
		List<MailMessage> newMails = pop3Client.listEmails(this.mailMessages);

		if (newMails != null && !newMails.isEmpty()) {
			this.mailMessages.addAll(newMails);
		}

		loadListEmailOfUser();
		toggleMenu(null);
	}

	@Override
	public void initialize(URL arg0, ResourceBundle arg1) {

		vBoxInScroll.heightProperty().addListener((obs, oldVal, newVal) -> {
			scrollPane.setVvalue(1.0);
		});
		scrollPane.setFitToWidth(true);

		pop3Client = GmailPOP3Client.getInstance();
		smtpClient = GmailSMTPClient.getInstance();
	}

	private void loadListEmailOfUser() {

		if (mailMessages != null && !mailMessages.isEmpty()) {

			List<MailMessage> snapshot = new ArrayList<>(mailMessages);
			List<Node> rendered = new ArrayList<>();

			for (MailMessage msg : snapshot) {
//				boolean isSend = msg.getSenderId().equals(user.getEmail());

				try {

					FXMLLoader loader = new FXMLLoader(
							getClass().getResource("/view/component/nodeMailReceiveAndSend.fxml"));
					Node node = loader.load();

					nodeMailReceiveAndSendController nodeController = loader.getController();

					nodeController.setUpMailMessage(msg);

					nodeController.setVisibleView(check -> {
						if (check) {
							vBoxInScroll.getChildren().clear();

							FXMLLoader loaderAllView = new FXMLLoader(
									getClass().getResource("/view/component/view_Email.fxml"));
							Node nodeAllView;
							try {
								nodeAllView = loaderAllView.load();

								ViewEmailController viewEmailController = loaderAllView.getController();

								viewEmailController.setEmailReceive(msg);

								viewEmailController.setcheckCallBackViewEmail(checkReturn -> {
									if (checkReturn) {
										vBoxInScroll.getChildren().clear();

										setUser(user, mailMessages);

										nodeController.setVisibleViewMail = null;
									}
								});

								vBoxInScroll.getChildren().add(nodeAllView);
							} catch (IOException e) {
								e.printStackTrace();
							}

						}
					});

					nodeController.setDelete(check -> {
						if (check) {
							try {
								if (pop3Client.deleteEmailByUID(msg.getUidl())) {
									this.mailMessages.remove(msg);

									vBoxInScroll.getChildren().clear();
									
									Platform.runLater(() -> commonController.alertInfo(AlertType.INFORMATION, "Success",
											"Xóa thư đến thành công"));

									loadListEmailOfUser();
								} else {
									Platform.runLater(() -> commonController.alertInfo(AlertType.ERROR, "Fail",
											"Xóa thư đến thất bại"));
								}
							} catch (IOException e) {
								e.printStackTrace();
							}
						}
					});

					rendered.add(node);
				} catch (IOException e) {
					e.printStackTrace();
				}

			}
			Platform.runLater(() -> vBoxInScroll.getChildren().addAll(rendered));
		} else {
			Platform.runLater(() -> {
				Label alert = new Label("Bạn không có thư đến !!!");
				alert.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-font-size: 14px;");
				vBoxInScroll.getChildren().add(alert);
			});
		}
	}

}
