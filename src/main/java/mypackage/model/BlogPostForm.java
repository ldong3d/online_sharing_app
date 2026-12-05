package mypackage.model;

/** JSON body for creating or changing a blog post. A null text on update means "rename only". */
public class BlogPostForm {

	private String topic;
	private String text;

	public String getTopic() {
		return topic;
	}

	public void setTopic(String topic) {
		this.topic = topic;
	}

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}
}
