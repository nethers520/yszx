package com.yunshu.zhixue.modules.content.service;

import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BilibiliLinkParserTest {

    @Test
    void parseBvId_rawBvId_returnsNormalized() {
        assertEquals("BV1xx411c7mD", BilibiliLinkParser.parseBvId("BV1xx411c7mD"));
        assertEquals("BV1xx411c7mD", BilibiliLinkParser.parseBvId("  BV1xx411c7mD  "));
    }

    @Test
    void parseBvId_fullUrlWithQuery_returnsBvId() {
        assertEquals("BV1xx411c7mD",
                BilibiliLinkParser.parseBvId("https://www.bilibili.com/video/BV1xx411c7mD/?spm_id_from=333.999"));
        assertEquals("BV1xx411c7mD",
                BilibiliLinkParser.parseBvId("https://m.bilibili.com/video/BV1xx411c7mD?p=1"));
    }

    @Test
    void parseBvId_lowercasePrefix_normalizesPrefix() {
        assertEquals("BV1xx411c7mD", BilibiliLinkParser.parseBvId("bv1xx411c7mD"));
    }

    @Test
    void parseBvId_invalidLink_throws() {
        BizException ex = assertThrows(BizException.class,
                () -> BilibiliLinkParser.parseBvId("https://www.bilibili.com/video/av170001"));
        assertEquals(ErrorCode.INVALID_BILIBILI_LINK, ex.getErrorCode());

        BizException tooLong = assertThrows(BizException.class,
                () -> BilibiliLinkParser.parseBvId("BV1xx411c7mDEXTRA"));
        assertEquals(ErrorCode.INVALID_BILIBILI_LINK, tooLong.getErrorCode());

        assertThrows(BizException.class, () -> BilibiliLinkParser.parseBvId(null));
    }

    @Test
    void videoUrl_buildsCanonicalUrl() {
        assertEquals("https://www.bilibili.com/video/BV1xx411c7mD", BilibiliLinkParser.videoUrl("BV1xx411c7mD"));
    }
}
