package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;

import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.HttpMethod;
import org.apache.commons.httpclient.methods.PostMethod;
import org.apache.commons.httpclient.methods.StringRequestEntity;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class GoogieSpellProxyTest {

	@Test
	public void forwardsTextToSpellServiceAndRelaysStatusAndBody() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/googiespell.do");
		request.addParameter("lang", "en");
		request.addParameter("textstring", "<spellrequest><text>helo</text></spellrequest>");
		MockHttpServletResponse response = new MockHttpServletResponse();

		try (MockedConstruction<HttpClient> clients = mockConstruction(HttpClient.class,
				(client, context) -> when(client.executeMethod(any(HttpMethod.class))).thenReturn(200));
				MockedConstruction<PostMethod> posts = mockConstruction(PostMethod.class,
						(post, context) -> when(post.getResponseBodyAsString()).thenReturn("<spellresult/>"))) {

			new GoogieSpellProxy().doPost(request, response);

			PostMethod post = posts.constructed().get(0);
			verify(post).addParameter("lang", "en");
			verify(post).setRequestHeader("Content-type", "text/xml; charset=UTF-8");
			ArgumentCaptor<StringRequestEntity> entity = ArgumentCaptor.forClass(StringRequestEntity.class);
			verify(post).setRequestEntity(entity.capture());
			assertEquals("<spellrequest><text>helo</text></spellrequest>", entity.getValue().getContent());
			verify(clients.constructed().get(0)).executeMethod(post);
			verify(post).releaseConnection();
		}

		assertEquals(200, response.getStatus());
		assertEquals("<spellresult/>", response.getContentAsString());
	}

	@Test
	public void releasesConnectionWhenTheServiceFails() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/googiespell.do");
		request.addParameter("lang", "en");
		request.addParameter("textstring", "<x/>");

		try (MockedConstruction<HttpClient> clients = mockConstruction(HttpClient.class,
				(client, context) -> when(client.executeMethod(any(HttpMethod.class)))
						.thenThrow(new IOException("unreachable")));
				MockedConstruction<PostMethod> posts = mockConstruction(PostMethod.class)) {
			try {
				new GoogieSpellProxy().doPost(request, new MockHttpServletResponse());
				org.junit.Assert.fail("expected the IOException to propagate");
			} catch (IOException expected) {
				assertEquals("unreachable", expected.getMessage());
			}
			verify(posts.constructed().get(0)).releaseConnection();
		}
	}

	@Test
	public void targetsTheGoogleSpellEndpoint() {
		assertEquals("https://www.google.com/tbproxy/spell", GoogieSpellProxy.googleUrl);
	}
}
