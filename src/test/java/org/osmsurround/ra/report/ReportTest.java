package org.osmsurround.ra.report;

import static org.junit.Assert.*;

import org.junit.Test;

public class ReportTest {

	@Test
	public void testGoneReportNotValidForExport() throws Exception {
		assertFalse(new Report(true).isValidForExport());
	}
}
