package org.osmsurround.ra;

import static org.junit.Assert.*;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.Properties;

import org.junit.Test;

public class MessagesTest {

	private static final String[] ERROR_CODES = { "relation.gone", "relation.not.found", "osm.api.busy",
			"osm.api.unavailable", "osm.api.error", "overpass.unavailable", "overpass.outdated" };

	private void assertMessages(String fileName) throws Exception {
		Properties properties = new Properties();
		Reader reader = new InputStreamReader(new FileInputStream("src/main/webapp/WEB-INF/messages/" + fileName),
				"UTF-8");
		try {
			properties.load(reader);
		}
		finally {
			reader.close();
		}
		for (String errorCode : ERROR_CODES) {
			assertNotNull(fileName + ": " + errorCode, properties.getProperty(errorCode));
			assertNotNull(fileName + ": " + errorCode + ".desc", properties.getProperty(errorCode + ".desc"));
		}
	}

	@Test
	public void testErrorMessagesEnglish() throws Exception {
		assertMessages("content.properties");
	}

	@Test
	public void testErrorMessagesGerman() throws Exception {
		assertMessages("content_de.properties");
	}
}
