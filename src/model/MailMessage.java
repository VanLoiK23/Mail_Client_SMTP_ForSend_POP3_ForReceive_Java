package model;

import lombok.Data;

@Data
public class MailMessage {

	private Integer index;
	private String from;
	private String to;
	private String subject;
	private String body;
	private String date; 
	private String uidl;

	public MailMessage(String from, String to, String subject, String body, String date) {
		this.from = from;
		this.to = to;
		this.subject = subject;
		this.body = body;
		this.date = date;
	}

	public MailMessage() {
		super();
	}

}