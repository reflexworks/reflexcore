package jp.reflexworks.atom.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import jp.reflexworks.atom.entry.EntryBase;
import jp.reflexworks.atom.mapper.FeedTemplateMapper;

/**
 * template.xml の {最小~最大} 指定のテスト.
 * {N}   : N以下 (従来どおり)
 * {M~N} : M以上N以下 (従来どおり)
 * {M~}  : M以上 (修正前は「M以下」になっていた)
 * {~N}  : N以下 (修正前はチェックされていなかった)
 */
public class MinmaxRangeTest {

	private static final String SECRETKEY = "testsecret";

	private static final String[] TEMPLATE = {
		"default{}",
		"stock",
		" max_only(int){10}",
		" between(int){1~100}",
		" min_only(int){0~}",
		" min_only_long(long){0~}",
		" max_tilde(int){~10}",
		" negative_min(int){-5~}",
		" name(string){3~}",	// 型なしの {…} は Map 扱いになるので (string) を明示
	};

	private EntryBase parse(FeedTemplateMapper mp, String stockJson) throws Exception {
		return (EntryBase) mp.fromJSON("{\"entry\" : {\"stock\" : " + stockJson + "}}");
	}

	/** 検証してエラーメッセージを返す。エラーがなければ null。 */
	private String validate(FeedTemplateMapper mp, String stockJson) throws Exception {
		EntryBase entry = parse(mp, stockJson);
		List<String> groups = new ArrayList<>();
		try {
			entry.validate("123", groups);
			return null;
		} catch (ParseException e) {
			return e.getMessage();
		}
	}

	private void assertOk(FeedTemplateMapper mp, String json) throws Exception {
		String msg = validate(mp, json);
		assertEquals("expected valid: " + json, null, msg);
	}

	private void assertNg(FeedTemplateMapper mp, String json, String expected) throws Exception {
		String msg = validate(mp, json);
		if (msg == null) {
			fail("expected error: " + json);
		}
		assertTrue("message=" + msg, msg.indexOf(expected) >= 0);
	}

	@Test
	public void testMaxOnlyIsUnchanged() throws Exception {
		FeedTemplateMapper mp = new FeedTemplateMapper(TEMPLATE, null, 30, SECRETKEY);
		assertOk(mp, "{\"max_only\" : 10}");
		assertNg(mp, "{\"max_only\" : 11}", "Maximum number of 'max_only' exceeded.");
	}

	@Test
	public void testBetweenIsUnchanged() throws Exception {
		FeedTemplateMapper mp = new FeedTemplateMapper(TEMPLATE, null, 30, SECRETKEY);
		assertOk(mp, "{\"between\" : 1}");
		assertOk(mp, "{\"between\" : 100}");
		assertNg(mp, "{\"between\" : 0}", "Minimum number of 'between' not met.");
		assertNg(mp, "{\"between\" : 101}", "Maximum number of 'between' exceeded.");
	}

	@Test
	public void testMinOnly() throws Exception {
		FeedTemplateMapper mp = new FeedTemplateMapper(TEMPLATE, null, 30, SECRETKEY);
		assertOk(mp, "{\"min_only\" : 0}");
		assertOk(mp, "{\"min_only\" : 2147483647}");	// 修正前はここで「最大0」エラー
		assertNg(mp, "{\"min_only\" : -1}", "Minimum number of 'min_only' not met.");
		assertOk(mp, "{\"min_only_long\" : 9223372036854775807}");
		assertNg(mp, "{\"min_only_long\" : -1}", "Minimum number of 'min_only_long' not met.");
		assertOk(mp, "{\"negative_min\" : -5}");
		assertNg(mp, "{\"negative_min\" : -6}", "Minimum number of 'negative_min' not met.");
	}

	@Test
	public void testMaxWithTilde() throws Exception {
		FeedTemplateMapper mp = new FeedTemplateMapper(TEMPLATE, null, 30, SECRETKEY);
		assertOk(mp, "{\"max_tilde\" : 10}");
		assertNg(mp, "{\"max_tilde\" : 11}", "Maximum number of 'max_tilde' exceeded.");	// 修正前はチェックなし
	}

	@Test
	public void testStringMinLength() throws Exception {
		FeedTemplateMapper mp = new FeedTemplateMapper(TEMPLATE, null, 30, SECRETKEY);
		assertOk(mp, "{\"name\" : \"abc\"}");
		assertNg(mp, "{\"name\" : \"ab\"}", "Minimum length of 'name' not met.");
	}

	@Test
	public void testNullIsNotChecked() throws Exception {
		FeedTemplateMapper mp = new FeedTemplateMapper(TEMPLATE, null, 30, SECRETKEY);
		assertOk(mp, "{\"between\" : 50}");	// min_only など未指定(null)の項目はチェックしない
	}
}
