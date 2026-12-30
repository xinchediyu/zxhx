# -*- coding: utf-8 -*-
"""级联下线/上线 + 删除闸门 实测（2026-12-24）：
A. 一次性链路：学科→阶段→路线 的级联下线与严格对称恢复（对照快照）
B. 一次性链路：从下往上删除闸门 409 文案 + 逐级删除 200
C. 学员端：阶段课程全部下线后路线详情该阶段 courses 为空（前端提示触发条件）
数据：A/C 用演示数据 roundtrip（前后状态还原），B 自建自删。
"""
import json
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


def main():
    admin = login("admin", "123456")

    def g(path):
        body, err = call("GET", path, token=admin)
        assert err is None, f"GET {path} -> {body}"
        return body["data"]

    # ---------- 快照 ----------
    subjects = g("/api/admin/subjects?pageSize=100")["list"]
    stages = g("/api/admin/stages?pageSize=100")["list"]
    courses = g("/api/admin/courses?pageSize=100")["list"]
    routes = g("/api/admin/routes?pageSize=100")["list"]
    route_detail = {r["id"]: g(f"/api/admin/routes/{r["id"]}") for r in routes}
    kps = []
    for s in subjects:
        kps += g(f"/api/admin/knowledge-points?subject_id={s['id']}&pageSize=100")["list"]

    S = lambda x: str(x)  # 接口 id 类型混杂（字符串/数字），统一转 str 比较
    stage_by_id = {S(s["id"]): s for s in stages}
    route_stage_ids = {S(rid): [S(x["stage_id"]) for x in d.get("stages", [])]
                       for rid, d in route_detail.items()}

    def snapshot_row(kind, row_id):
        table = {"subject": subjects, "stage": stages, "course": courses,
                 "route": routes, "kp": kps}[kind]
        return next((r for r in table if S(r["id"]) == S(row_id)), None)

    # ---------- A. 级联 roundtrip：选一个已发布、且被路线引用的学科 ----------
    print("== A. 级联下线 → 严格对称恢复 ==")
    target = None
    for sub in subjects:
        if sub["status"] != "published":
            continue
        st_ids = [S(s["id"]) for s in stages
                  if S(s["subject_id"]) == S(sub["id"]) and str(s["deleted"]) == "0"]
        if not st_ids:
            continue
        referencing = [rid for rid, sids in route_stage_ids.items()
                       if any(i in sids for i in st_ids)]
        if referencing:
            target = (sub, st_ids, referencing)
            break
    assert target, "找不到被路线引用的已发布学科"
    sub, st_ids, rid_ids = target
    print(f"  目标学科: {sub['subject_name']} (id={sub['id']}), 阶段={st_ids}, 路线={rid_ids}")

    def refresh():
        """重新拉全量（用于 roundtrip 对照）"""
        subs = g("/api/admin/subjects?pageSize=100")["list"]
        sts = g("/api/admin/stages?pageSize=100")["list"]
        crs = g("/api/admin/courses?pageSize=100")["list"]
        rts = g("/api/admin/routes?pageSize=100")["list"]
        kps2 = []
        for s in subs:
            kps2 += g(f"/api/admin/knowledge-points?subject_id={s['id']}&pageSize=100")["list"]
        return subs, sts, crs, rts, kps2

    # 子树课程/知识点/路线集合（按快照）
    stage_ids = st_ids
    course_ids = [S(c["id"]) for c in courses
                  if S(c["stage_id"]) in stage_ids and str(c["deleted"]) == "0"]
    domain_ids, label_ids = [], []
    for st in stages:
        if S(st["id"]) in stage_ids:
            for k in kps:
                if (S(k["subject_id"]) == S(st["subject_id"]) and int(k["kp_level"]) == 1
                        and k["kp_name"] == st["stage_name"] and str(k["deleted"]) == "0"):
                    domain_ids.append(S(k["id"]))
                    label_ids += [S(x["id"]) for x in kps
                                  if S(x["parent_id"]) == S(k["id"]) and str(x["deleted"]) == "0"]
    route_ids = [S(r) for r in rid_ids]
    print(f"  子树: 阶段{len(stage_ids)} 课程{len(course_ids)} 知识域{len(domain_ids)} "
          f"标签{len(label_ids)} 路线{len(route_ids)}")

    # 下线
    body, err = call("PUT", f"/api/admin/content/subject/{sub['id']}/status",
                     {"target_status": "offline"}, admin)
    check("下线学科接口 200", err is None, str(body))
    subs2, sts2, crs2, rts2, kps2 = refresh()
    m = {("s", S(r["id"])): r for r in subs2}
    check("学科→已下线", m[("s", sub["id"])]["status"] == "offline")
    st_map = {S(r["id"]): r for r in sts2}
    bad = [i for i in stage_ids if st_map[i]["status"] != "offline"]
    check("阶段→全部下线", not bad, f"bad={bad} states={[st_map[i]['status'] for i in stage_ids]}")
    c_map = {S(r["id"]): r for r in crs2}
    bad = [i for i in course_ids if c_map[i]["status"] == "published"]
    check("课程→全部下线(published残留=0)", not bad, f"bad={bad}")
    k_map = {S(r["id"]): r for r in kps2}
    bad = [i for i in domain_ids + label_ids if k_map.get(i, {}).get("status") == "published"]
    check("知识域+标签→全部下线", not bad, f"bad={bad}")
    r_map = {S(r["id"]): r for r in rts2}
    bad = [i for i in route_ids if r_map[i]["status"] == "published"]
    check("引用路线→全部下线", not bad, f"bad={[(i, r_map[i]['status']) for i in route_ids]}")

    # 重新上线（严格对称）
    body, err = call("PUT", f"/api/admin/content/subject/{sub['id']}/status",
                     {"target_status": "published"}, admin)
    check("重新上线接口 200", err is None, str(body))
    subs3, sts3, crs3, rts3, kps3 = refresh()
    st3 = {S(r["id"]): r for r in sts3}
    c3 = {S(r["id"]): r for r in crs3}
    k3 = {S(r["id"]): r for r in kps3}
    r3 = {S(r["id"]): r for r in rts3}
    s3 = {S(r["id"]): r for r in subs3}
    check("学科→恢复已发布", s3[sub["id"]]["status"] == "published")
    diffs, flips = [], []
    for kind, ids, table_now in [("stage", stage_ids, st3), ("course", course_ids, c3),
                                 ("kp", domain_ids + label_ids, k3), ("route", route_ids, r3)]:
        for i in ids:
            before = snapshot_row("stage" if kind == "stage" else
                                  "course" if kind == "course" else
                                  "route" if kind == "route" else "kp", i)
            b, a = before["status"], table_now[i]["status"]
            if b == "published" and a != "published":
                diffs.append((kind, i, b, a))
            elif b == "offline" and a == "published":
                flips.append((kind, i))
    check("原先已发布的子树全部恢复", not diffs, f"diffs={diffs}")
    print(f"  严格对称翻转(原offline→published，拍板接受): {len(flips)} 个 {flips[:5]}")

    # ---------- B. 删除闸门（自建自删） ----------
    print("== B. 从下往上删除闸门 ==")
    import time
    stamp = int(time.time())
    body, err = call("POST", "/api/admin/subjects",
                     {"subject_name": f"it闸门学科_{stamp}"}, admin)
    check("建学科", err is None, str(body))
    sid = body["data"]["id"]
    body, err = call("POST", "/api/admin/stages",
                     {"subject_id": sid, "stage_name": f"it闸门阶段_{stamp}"}, admin)
    check("建阶段", err is None, str(body))
    tid = body["data"]["id"]
    body, err = call("POST", "/api/admin/routes",
                     {"route_name": f"it闸门路线_{stamp}",
                      "stages": [{"stage_id": tid, "sort_order": 1}]}, admin)
    check("建路线(引用阶段)", err is None, str(body))
    rid = body["data"]["id"]

    body, err = call("DELETE", f"/api/admin/stages/{tid}?confirm=true", token=admin)
    check("阶段有路线引用→409", err == 409, f"err={err} body={body}")
    check("路线引用文案", "路线引用" in (body.get("message") or ""), body.get("message"))
    body, err = call("DELETE", f"/api/admin/subjects/{sid}?confirm=true", token=admin)
    check("学科有未删阶段→409", err == 409, f"err={err} body={body}")
    check("从下往上文案", "从下往上" in (body.get("message") or ""), body.get("message"))
    body, err = call("DELETE", f"/api/admin/routes/{rid}?confirm=true", token=admin)
    check("路线确认即删→200", err is None, str(body))
    body, err = call("DELETE", f"/api/admin/stages/{tid}?confirm=true", token=admin)
    check("路线删净后阶段可删→200", err is None, str(body))
    body, err = call("DELETE", f"/api/admin/subjects/{sid}?confirm=true", token=admin)
    check("阶段删净后学科可删→200", err is None, str(body))

    # ---------- C. 学员端阶段空课程（前端提示触发条件） ----------
    print("== C. 学员端阶段课程全下线 ==")
    pub_routes = [r for r in routes if r["status"] == "published"]
    done = False
    for r in pub_routes:
        sids = route_stage_ids.get(r["id"], [])
        # 找一个有可见课程的阶段
        target_stage, victim_courses = None, []
        for st_id in sids:
            vs = [c for c in course_ids if S(c["stage_id"]) == st_id]
            # 用学员端详情确认可见
            body, err = call("GET", f"/api/student/routes/{r['id']}")
            if err:
                continue
            for sst in body["data"].get("stages", []):
                if S(sst["id"]) == st_id and sst.get("courses"):
                    target_stage = st_id
                    victim_courses = [c["id"] for c in sst["courses"]]
                    break
            if target_stage:
                break
        if not target_stage:
            continue
        # 下线该阶段全部课程（单点下线无级联）
        for cid in victim_courses:
            call("PUT", f"/api/admin/content/course/{cid}/status",
                 {"target_status": "offline"}, admin)
        body, err = call("GET", f"/api/student/routes/{r['id']}")
        st_list = body["data"].get("stages", []) if err is None else []
        hit = next((s for s in st_list if S(s["id"]) == target_stage), None)
        check("阶段仍可见且课程为空(前端筹备中提示触发)",
              hit is not None and not hit.get("courses"),
              f"stage={hit}")
        # 恢复课程
        for cid in victim_courses:
            call("PUT", f"/api/admin/content/course/{cid}/status",
                 {"target_status": "published"}, admin)
        body, err = call("GET", f"/api/student/routes/{r['id']}")
        st_list = body["data"].get("stages", []) if err is None else []
        hit = next((s for s in st_list if S(s["id"]) == target_stage), None)
        check("课程恢复可见", hit is not None and len(hit.get("courses", [])) == len(victim_courses),
              f"courses={hit.get('courses') if hit else None}")
        done = True
        break
    if not done:
        check("学员端空阶段场景", False, "未找到含可见课程的已发布路线")

    print(f"\n级联实测：PASS={len(PASS)} FAIL={len(FAIL)}")
    for f in FAIL:
        print(f"  ✗ {f}")
    return 1 if FAIL else 0


if __name__ == "__main__":
    sys.exit(main())
