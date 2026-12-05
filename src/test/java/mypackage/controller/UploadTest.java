package mypackage.controller;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class UploadTest {

	private static final String BOUNDARY = "----testboundary";

	private JdbcMocks db;
	private MockHttpServletResponse response;

	@Before
	public void setUp() {
		db = new JdbcMocks();
		ReflectionTestUtils.setField(Upload.class, "ds", db.dataSource);
		response = new MockHttpServletResponse();
	}

	@After
	public void tearDown() {
		ReflectionTestUtils.setField(Upload.class, "ds", null);
	}

	/** Builds a multipart/form-data POST with one form field and one file part. */
	private static MockHttpServletRequest multipart(String fileName, String content) {
		String body = "--" + BOUNDARY + "\r\n"
				+ "Content-Disposition: form-data; name=\"comment\"\r\n\r\n"
				+ "ignored form field\r\n"
				+ "--" + BOUNDARY + "\r\n"
				+ "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n"
				+ "Content-Type: application/octet-stream\r\n\r\n"
				+ content + "\r\n"
				+ "--" + BOUNDARY + "--\r\n";
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/upload.do");
		request.setRemoteUser("alice");
		request.setContentType("multipart/form-data; boundary=" + BOUNDARY);
		request.setContent(body.getBytes(StandardCharsets.UTF_8));
		return request;
	}

	@Test
	public void storesUploadedFileInTheDatabase() throws Exception {
		MockHttpServletRequest request = multipart("note.txt", "hello");
		request.addParameter("folderpath", "home/docs");

		new Upload().doPost(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.connection).prepareStatement(sql.capture());
		assertTrue(sql.getValue().startsWith("insert into user_file set user_name=\"alice\", folder_path=\"home/docs\","
				+ " file_name=\"note.txt\",file_size=\"5\""));
		ArgumentCaptor<byte[]> bytes = ArgumentCaptor.forClass(byte[].class);
		verify(db.preparedStatement).setBytes(org.mockito.ArgumentMatchers.eq(1), bytes.capture());
		assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), bytes.getValue());
		verify(db.connection).commit();
		assertEquals("{upload:success}", response.getContentAsString());
	}

	@Test
	public void browserSuppliedPathIsStrippedFromFileName() throws Exception {
		MockHttpServletRequest request = multipart("C:\\Users\\someone\\note.txt", "hello");

		new Upload().doPost(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.connection).prepareStatement(sql.capture());
		assertTrue(sql.getValue().contains("folder_path=\"home\", file_name=\"note.txt\""));
	}

	@Test
	public void databaseFailureIsReported() throws Exception {
		when(db.connection.prepareStatement(anyString())).thenThrow(new SQLException("duplicate"));

		new Upload().doPost(multipart("note.txt", "hello"), response);

		assertEquals("{upload: failed}", response.getContentAsString());
		verify(db.connection).close();
	}

	@Test
	public void nonMultipartRequestIsReportedAsFailure() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/upload.do");
		request.setContentType("text/plain");
		request.setContent("hello".getBytes(StandardCharsets.UTF_8));

		new Upload().doPost(request, response);

		assertEquals("{upload: failed}", response.getContentAsString());
		verifyNoInteractions(db.dataSource);
	}
}
