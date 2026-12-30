-- 2026-12-27 拍板：course.cover_url 字段移除——课程封面统一为 B 站视频封面 bilibili_video.cover_url
-- （前端展示只读 video.cover_url，缺失/加载失败用默认 SVG 占位），course 不再自存封面。
ALTER TABLE course DROP COLUMN cover_url;
