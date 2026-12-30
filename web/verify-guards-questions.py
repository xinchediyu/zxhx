# -*- coding: utf-8 -*-
"""发布守卫 + 标签-题目级联 + 标签题目闸门 实测（2026-12-25）：
A. 守卫 409 三场景（下线学科后单独上线 课程/阶段/路线）→ 恢复学科
B. 标签-题目级联 roundtrip（下线标签→关联 onshelf 版本全 offshelf→上线恢复）
C. 最小标签被题目引用删除 409（只试不删）
数据：全部 roundtrip 还原；C 只触发 409 不落删除。
"""
import json
import re
import subprocess
import sys
import urllib.error
import urllib.request

BASE = "http://localhost:8080"
PASS, FAIL = [], []


def check(name, cond, detail=""):
    if cond:
        PASS.append(name)
        print(f"  PASS | {name}")
    else:
        FAIL.append(name)
        print(f"  FAIL | {name} {detail}")


def call(method, path, data=None, token=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, method=method,
                                 data=json.dumps(data).encode() if data is not None else None,
                                 headers=headers)
    try:
        with urllib.request.urlopen(req) as resp:
            return json.load(resp), None
    except urllib.error.HTTPError as e:
        try:
            body = json.load(e)
        except Exception:
            body = {}
        return body, e.code


def login(username, password):
    body, err = call("POST", "/api/admin/auth/login",
                     {"username": username, "password": password})
    assert err is None, f"login failed: {body}"
    return body["data"]["token"]


def mysql(query):
    """读 deploy/.env 的 root 密码执行 SQL（密码不回显）"""
    pw = None
    with open("deploy/.env", encoding="utf-8") as f:
        for line in f:
            m = re.match(r"^MYSQL_ROOT_PASSWORD=(.*)$", line.strip())
            if m:
                pw = m.group(1)
                break
    assert pw, "deploy/.env 缺 MYSQL_ROOT_PASSWORD"
    r = subprocess.run(
        ["mysql", "-h192.168.100.128", "-P3307", "-uroot", f"-p{pw}",
         "--default-character-set=utf8mb4", "zxhx", "-N", "-B", "-e", query],
        capture_output=True, text=True, encoding="utf-8", errors="replace")
    if r.returncode != 0:
        raise RuntimeError(f"mysql failed: {r.stderr[:300]}")
    return r.stdout.strip()


def put_status(token, type_, id_, target):
    return call("PUT", f"/api/admin/content/{type_}/{id_}/status",
                {"target_status": target}, token)


def main():
    admin = login("admin", "123456")

    def g(path):
        body, err = call("GET", path, token=admin)
        assert err is None, f"GET {path} -> {body}"
        return body["data"]

    S = lambda x: str(x)

    # ================= A. 守卫 409 =================
    print("== A. 发布守卫（下线学科后单独上线） ==")
    SUB = "3"  # Web 前端
    subs = {S(x["id"]): x for x in g("/api/admin/subjects?pageSize=100")["list"]}
    stages = {S(x["id"]): x for x in g("/api/admin/stages?pageSize=100")["list"]}
    st_ids = [i for i, x in stages.items()
              if S(x["subject_id"]) == SUB and str(x["deleted"]) == "0"]
    courses = {S(x["id"]): x for x in g("/api/admin/courses?pageSize=100")["list"]}
    c_ids = [i for i, x in courses.items() if S(x["stage_id"]) in st_ids]
    assert c_ids, "Web 前端下应有课程"

    # 快照
    snap = {
        "subject": subs[SUB]["status"],
        "stages": {i: stages[i]["status"] for i in st_ids},
        "courses": {i: courses[i]["status"] for i in c_ids},
    }

    body, err = put_status(admin, "subject", SUB, "offline")
    check("下线 Web 前端 200", err is None, body)

    # 路线守卫（route2 = 阶段4(Web前端) + 阶段5(后端) → 恰 1 个未发布阶段）
    body, err = put_status(admin, "route", "2", "published")
    check("路线单独上线→409", err == 409, f"err={err} {body}")
    check("路线守卫文案", body.get("message") == "存在 1 个未发布阶段，请先发布阶段后再发布路线",
          body.get("message"))
    # 阶段守卫（学科未发布）
    body, err = put_status(admin, "stage", st_ids[0], "published")
    check("阶段单独上线→409", err == 409, f"err={err} {body}")
    check("阶段守卫文案", body.get("message") == "所属学科未发布，请先发布学科后再发布阶段",
          body.get("message"))
    # 课程守卫（阶段未发布）
    body, err = put_status(admin, "course", c_ids[0], "published")
    check("课程单独上线→409", err == 409, f"err={err} {body}")
    check("课程守卫文案", body.get("message") == "所属阶段未发布，请先发布阶段后再发布课程",
          body.get("message"))

    # 恢复：重新上线学科（级联 + 守卫顶层放行）
    body, err = put_status(admin, "subject", SUB, "published")
    check("重新上线学科 200", err is None, body)
    subs2 = {S(x["id"]): x for x in g("/api/admin/subjects?pageSize=100")["list"]}
    stages2 = {S(x["id"]): x for x in g("/api/admin/stages?pageSize=100")["list"]}
    courses2 = {S(x["id"]): x for x in g("/api/admin/courses?pageSize=100")["list"]}
    check("学科恢复已发布", subs2[SUB]["status"] == "published")
    diff = [(i, snap["stages"][i], stages2[i]["status"]) for i in st_ids
            if snap["stages"][i] == "published" and stages2[i]["status"] != "published"]
    diff += [(i, snap["courses"][i], courses2[i]["status"]) for i in c_ids
             if snap["courses"][i] == "published" and courses2[i]["status"] != "published"]
    check("阶段/课程全部恢复", not diff, diff)
    # 路线守卫复检：恢复后路线应已随级联恢复
    r2 = g("/api/admin/routes?pageSize=100")["list"]
    r2 = next(x for x in r2 if S(x["id"]) == "2")
    check("路线随级联恢复已发布", r2["status"] == "published", r2["status"])

    # ================= B. 标签-题目级联 =================
    print("== B. 标签 - 题目级联 roundtrip ==")
    rows = mysql("""
        SELECT DISTINCT k.id, k.kp_name, k.subject_id, d.id, d.kp_name, d.status, s.id, s.status, sub.status
        FROM question_knowledge_rel r
        JOIN question_version v ON v.id = r.question_version_id AND v.deleted = 0 AND v.status = 'onshelf'
        JOIN knowledge_point k ON k.id = r.knowledge_point_id AND k.deleted = 0 AND k.status = 'published'
        JOIN knowledge_point d ON d.id = k.parent_id AND d.deleted = 0 AND d.status = 'published'
        JOIN stage s ON s.subject_id = d.subject_id AND s.stage_name = d.kp_name AND s.deleted = 0 AND s.status = 'published'
        JOIN subject sub ON sub.id = k.subject_id AND sub.deleted = 0 AND sub.status = 'published'
        LIMIT 5;""")
    candidates = [ln.split("\t") for ln in rows.splitlines() if ln]
    check("找到全链已发布的带题目标签", len(candidates) > 0, f"rows={len(candidates)}")
    if not candidates:
        print(f"\n守卫/级联实测：PASS={len(PASS)} FAIL={len(FAIL)}")
        return 1
    label_id = candidates[0][0]
    print(f"  目标标签 id={label_id}")

    ver_ids = mysql(f"""
        SELECT v.id FROM question_knowledge_rel r
        JOIN question_version v ON v.id = r.question_version_id AND v.deleted = 0
        WHERE r.knowledge_point_id = {label_id};""")
    ver_list = [v for v in ver_ids.splitlines() if v]
    before = mysql(f"SELECT status FROM question_version WHERE id IN ({','.join(ver_list)});").splitlines()
    print(f"  关联版本 {len(ver_list)} 个，下线前状态: {sorted(set(before))}")

    body, err = put_status(admin, "knowledge-point", label_id, "offline")
    check("下线标签 200", err is None, body)
    after_off = mysql(f"SELECT status FROM question_version WHERE id IN ({','.join(ver_list)});").splitlines()
    check("关联版本全部 offshelf", after_off and all(s == "offshelf" for s in after_off),
          f"states={sorted(set(after_off))}")
    # 标签本身
    kstat = mysql(f"SELECT status FROM knowledge_point WHERE id = {label_id};")
    check("标签已下线", kstat == "offline", kstat)

    body, err = put_status(admin, "knowledge-point", label_id, "published")
    check("上线标签 200（守卫全链通过）", err is None, body)
    after_on = mysql(f"SELECT status FROM question_version WHERE id IN ({','.join(ver_list)});").splitlines()
    check("关联版本全部恢复 onshelf（跳过再审）",
          after_on and all(s == "onshelf" for s in after_on),
          f"states={sorted(set(after_on))}")
    kstat = mysql(f"SELECT status FROM knowledge_point WHERE id = {label_id};")
    check("标签恢复已发布", kstat == "published", kstat)

    # ================= C. 标签删除闸门 =================
    print("== C. 最小标签题目引用删除闸门 ==")
    body, err = call("DELETE", f"/api/admin/knowledge-points/{label_id}?confirm=true", token=admin)
    check("带题目标签删除→409", err == 409, f"err={err} {body}")
    check("标签闸门文案", "道题目引用" in (body.get("message") or ""), body.get("message"))
    still = mysql(f"SELECT deleted FROM knowledge_point WHERE id = {label_id};")
    check("标签未被删除", still == "0", still)

    print(f"\n守卫/级联/闸门实测：PASS={len(PASS)} FAIL={len(FAIL)}")
    for f in FAIL:
        print(("  FAIL-detail " + f).encode("gbk", "replace").decode("gbk"))
    return 1 if FAIL else 0


if __name__ == "__main__":
    sys.exit(main())
