package com.jimmyerc.ftask.support;

import com.jimmyerc.ftask.shared.domain.port.EmailSender;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keeps the emails in memory instead of sending them. */
public class RecordingEmailSender implements EmailSender {

	private static final Pattern CODE = Pattern.compile("\\b(\\d{6})\\b");

	private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();

	@Override
	public void send(EmailMessage message) {
		sent.add(message);
	}

	public List<EmailMessage> sentTo(String email) {
		return sent.stream().filter(message -> message.to().equals(email)).toList();
	}

	public String lastCodeSentTo(String email) {
		List<EmailMessage> messages = sentTo(email);
		if (messages.isEmpty()) {
			throw new AssertionError("No email was sent to " + email);
		}
		Matcher matcher = CODE.matcher(messages.getLast().body());
		if (!matcher.find()) {
			throw new AssertionError("The last email to " + email + " has no code");
		}
		return matcher.group(1);
	}

	public void clear() {
		sent.clear();
	}

}
