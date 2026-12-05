package mypackage.model;

/**
 * JSON body for creating or changing a blog post. A null text on update means "rename only".
 * postDate ("yyyy-MM-ddTHH:mm:ss") is for creating only: undoing a delete puts the post
 * back with the date it was first posted.
 */
public class BlogPostForm {

	private String topic;
	private String text;
	private String postDate;

	public String getPostDate() {
		return postDate;
	}

	public void setPostDate(String postDate) {
		this.postDate = postDate;
	}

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
