package com.yunshu.zhixue.modules.content.service;

import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * B 站视频链接 / BV 号解析：从提交的链接或 BV 号中提取并规范化为 12 位 bv_id（BV + 10 位字母数字）。
 *
 * <p>支持：纯 BV 号（如 BV1xx411c7mD）、完整播放链接（如 https://www.bilibili.com/video/BV1xx411c7mD/?p=1）、
 * 移动端链接、带分享文案的链接（如「【标题】 https://b23.tv/xxxx」含 BV 号文本）。</p>
 */
public final class BilibiliLinkParser {

    /** BV 号：BV 前缀 + 10 位字母数字，前后不能紧邻字母数字（避免误匹配长串） */
    private static final Pattern BV_PATTERN = Pattern.compile("(?i)(?<![0-9A-Za-z])BV([0-9A-Za-z]{10})(?![0-9A-Za-z])");

    private static final String VIDEO_URL_PREFIX = "https://www.bilibili.com/video/";

    private BilibiliLinkParser() {
    }

    /**
     * 解析出规范化的 BV 号。
     *
     * @throws BizException ErrorCode.INVALID_BILIBILI_LINK（无法识别时）
     */
    public static String parseBvId(String link) {
        if (link == null) {
            throw new BizException(ErrorCode.INVALID_BILIBILI_LINK);
        }
        Matcher matcher = BV_PATTERN.matcher(link.trim());
        if (!matcher.find()) {
            throw new BizException(ErrorCode.INVALID_BILIBILI_LINK);
        }
        return "BV" + matcher.group(1);
    }

    /** 按固定模板拼接播放地址 */
    public static String videoUrl(String bvId) {
        return bvId == null ? null : VIDEO_URL_PREFIX + bvId;
    }
}
