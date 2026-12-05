package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BlogTextTest {

	@Test
	public void encodesLikeTheOldJsps() {
		assertEquals("&#034;a&#034; &#039;b&#039; &lt;c&gt; d&#92;e", BlogText.encode("\"a\" 'b' <c> d\\e"));
	}

	@Test
	public void decodeReversesEncode() {
		String text = "He said \"hi\" & left <3 C:\\dir\\file 'ok'";
		assertEquals(text, BlogText.decode(BlogText.encode(text)));
	}

	@Test
	public void nullBecomesEmpty() {
		assertEquals("", BlogText.encode(null));
		assertEquals("", BlogText.decode(null));
	}

	@Test
	public void ampersandsAreLeftAlone() {
		assertEquals("Tom & Jerry", BlogText.encode("Tom & Jerry"));
	}
}
