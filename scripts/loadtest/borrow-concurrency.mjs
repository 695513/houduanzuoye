#!/usr/bin/env node
/**
 * 并发借还安全压测脚本（Node 18+，零依赖，直接使用内置 fetch）
 *
 * 验证四件事：
 *   1. 并发抢同一台设备：N 个用户同时提交借用，只允许 1 个成功，设备最终为 BORROWED，只产生 1 张借用单；
 *   2. 幂等提交：同一 Idempotency-Key 连续提交两次返回同一张借用单，不会重复占设备；
 *   3. 状态机 CAS：两个管理员并发审批同一张 PENDING 单据，只允许 1 个成功，另一个返回 409；
 *   4. 登录限流：同一 IP + 用户名连续 12 次错误密码，第 11 次起返回 429（业务码 1006）。
 *
 * 用法：
 *   node scripts/loadtest/borrow-concurrency.mjs            # 默认 20 个并发用户
 *   CONCURRENCY=50 node scripts/loadtest/borrow-concurrency.mjs
 *   BASE_URL=http://127.0.0.1:8080/api node scripts/loadtest/borrow-concurrency.mjs
 *
 * 说明：脚本会注册 load_ 前缀的临时用户并创建 LOAD- 前缀的临时设备；
 * 压测结束后请用仓库里给出的清理 SQL（或手工按前缀删除）把演示库恢复干净。
 */
const BASE = (process.env.BASE_URL || 'http://127.0.0.1:8080/api').replace(/\/$/, '');
const N = Number(process.env.CONCURRENCY || 20);
const ADMIN_USER = process.env.ADMIN_USER || 'admin';
const ADMIN_PASS = process.env.ADMIN_PASS || 'Admin@123';
const RUN_ID = Math.random().toString(36).slice(2, 8);
const PASSWORD = 'Load@1234';

let failures = 0;
function check(condition, label, detail = '') {
  if (condition) {
    console.log(`  ✅ ${label}${detail ? ' — ' + detail : ''}`);
  } else {
    failures++;
    console.log(`  ❌ ${label}${detail ? ' — ' + detail : ''}`);
  }
}

async function request(method, path, { token, body, headers = {} } = {}) {
  const res = await fetch(`${BASE}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  let json = null;
  try { json = await res.json(); } catch { /* 非 JSON 响应 */ }
  return { status: res.status, json };
}

async function registerAndLogin(username) {
  const reg = await request('POST', '/auth/register', {
    body: { username, password: PASSWORD, realName: `压测用户${username.slice(-4)}` },
  });
  if (reg.status !== 200 || reg.json?.code !== 0) {
    throw new Error(`注册失败 ${username}: ${reg.status} ${JSON.stringify(reg.json)}`);
  }
  const login = await request('POST', '/auth/login', { body: { username, password: PASSWORD } });
  if (login.status !== 200 || login.json?.code !== 0) {
    throw new Error(`登录失败 ${username}: ${login.status} ${JSON.stringify(login.json)}`);
  }
  return { username, token: login.json.data.token };
}

async function createDevice(adminToken, assetNo, name) {
  const res = await request('POST', '/devices', {
    token: adminToken,
    body: { assetNo, name, model: 'LoadTest-1', location: '压测区', categoryId: 1, remark: '并发压测临时设备' },
  });
  if (res.status !== 200 || res.json?.code !== 0) {
    throw new Error(`创建设备失败: ${res.status} ${JSON.stringify(res.json)}`);
  }
  return res.json.data;
}

async function listOrders(adminToken) {
  const res = await request('GET', '/borrows?page=1&size=100', { token: adminToken });
  return res.json?.data?.records ?? [];
}

async function main() {
  console.log(`\n=== 借用并发安全压测 (runId=${RUN_ID}, 并发数=${N}, 后端=${BASE}) ===\n`);

  // 0. 管理员登录
  const adminLogin = await request('POST', '/auth/login', { body: { username: ADMIN_USER, password: ADMIN_PASS } });
  if (adminLogin.status !== 200 || adminLogin.json?.code !== 0) {
    throw new Error(`管理员登录失败: ${adminLogin.status} ${JSON.stringify(adminLogin.json)}`);
  }
  const adminToken = adminLogin.json.data.token;

  // 1. 并发抢设备
  console.log('[1] 并发抢占同一台设备');
  const deviceId = await createDevice(adminToken, `LOAD-${RUN_ID}`, `压测设备-${RUN_ID}`);
  const users = [];
  for (let i = 0; i < N; i++) {
    users.push(await registerAndLogin(`load_${RUN_ID}_${i}`));
  }
  const concurrent = await Promise.all(users.map((u, i) => request('POST', '/borrows', {
    token: u.token,
    body: { deviceId, purpose: `并发压测-${i}`, borrowDays: 7 },
    headers: { 'Idempotency-Key': `race-${RUN_ID}-${i}` },
  })));
  const okCount = concurrent.filter(r => r.status === 200 && r.json?.code === 0).length;
  const conflictCount = concurrent.filter(r => r.status === 400 || r.status === 409).length;
  const serverErrors = concurrent.filter(r => r.status >= 500).length;
  check(okCount === 1, '只有 1 个用户借用成功', `成功=${okCount}`);
  check(conflictCount === N - 1, '其余请求被 CAS 拒绝（400/409）', `拒绝=${conflictCount}`);
  check(serverErrors === 0, '没有 5xx 服务器错误', `5xx=${serverErrors}`);

  const deviceAfter = await request('GET', `/devices/${deviceId}`, { token: adminToken });
  check(deviceAfter.json?.data?.status === 'BORROWED', '设备状态为 BORROWED', `status=${deviceAfter.json?.data?.status}`);
  const deviceOrders = (await listOrders(adminToken)).filter(o => o.deviceId === deviceId);
  check(deviceOrders.length === 1, '该设备只产生 1 张借用单', `单数=${deviceOrders.length}`);

  // 2. 幂等提交
  console.log('\n[2] 幂等提交（同一 Idempotency-Key 重复 POST）');
  const idemDeviceId = await createDevice(adminToken, `LOAD-IDEM-${RUN_ID}`, `幂等压测设备-${RUN_ID}`);
  const idemKey = `idem-${RUN_ID}-${users[0].username}`;
  const first = await request('POST', '/borrows', {
    token: users[0].token,
    body: { deviceId: idemDeviceId, purpose: '幂等压测', borrowDays: 7 },
    headers: { 'Idempotency-Key': idemKey },
  });
  const second = await request('POST', '/borrows', {
    token: users[0].token,
    body: { deviceId: idemDeviceId, purpose: '幂等压测', borrowDays: 7 },
    headers: { 'Idempotency-Key': idemKey },
  });
  check(first.status === 200 && first.json?.code === 0, '首次提交成功', `id=${first.json?.data}`);
  check(second.status === 200 && second.json?.code === 0 && second.json?.data === first.json?.data,
    '重复提交返回同一单号', `first=${first.json?.data} second=${second.json?.data}`);
  const idemOrders = (await listOrders(adminToken)).filter(o => o.deviceId === idemDeviceId);
  check(idemOrders.length === 1, '幂等提交没有产生重复借用单', `单数=${idemOrders.length}`);

  // 3. 状态机 CAS：并发审批同一张 PENDING 单据
  console.log('\n[3] 状态机 CAS（并发审批）');
  const approveOrderId = first.json?.data;
  const approveResults = await Promise.all([
    request('PUT', `/borrows/${approveOrderId}/approve`, { token: adminToken }),
    request('PUT', `/borrows/${approveOrderId}/approve`, { token: adminToken }),
  ]);
  const approveOk = approveResults.filter(r => r.status === 200 && r.json?.code === 0).length;
  const approveConflict = approveResults.filter(r => r.status === 409).length;
  check(approveOk === 1, '并发审批只有 1 次成功', `成功=${approveOk}`);
  check(approveConflict === 1, '另一次审批返回 409 冲突', `409=${approveConflict}`,
    approveResults.map(r => `${r.status}/${r.json?.code}`).join(','));

  // 4. 登录限流
  console.log('\n[4] 登录限流（同 IP + 用户名 12 次错误密码）');
  const rateUser = `rlprobe_${RUN_ID}`;
  const attempts = [];
  for (let i = 0; i < 12; i++) {
    attempts.push(await request('POST', '/auth/login', { body: { username: rateUser, password: 'wrong-password' } }));
  }
  const limited = attempts.filter(r => r.status === 429 && r.json?.code === 1006).length;
  const unauthorized = attempts.filter(r => r.status === 401).length;
  check(limited === 2, '第 11、12 次（超出 10 次/分钟配额）返回 429 + code 1006', `429=${limited}`);
  check(unauthorized === 10, '前 10 次正常校验密码返回 401', `401=${unauthorized}`);

  // 5. 清理提示
  const tempUsers = users.map(u => u.username).join(',');
  console.log(`\n=== 结果：${failures === 0 ? '全部通过 ✅' : `${failures} 项失败 ❌`} ===`);
  console.log(`压测临时数据：设备 id=${deviceId}、${idemDeviceId}；用户前缀 load_${RUN_ID}_、限流探测用户名 ${rateUser}`);
  console.log('清理 SQL（在 lab_db 执行）：');
  console.log(`  DELETE FROM audit_log WHERE detail LIKE '%${RUN_ID}%' OR target_id IN (${deviceId},${idemDeviceId}) OR operator_id IN (SELECT id FROM sys_user WHERE username LIKE 'load_${RUN_ID}_%');`);
  console.log(`  DELETE FROM borrow_order WHERE device_id IN (${deviceId},${idemDeviceId});`);
  console.log(`  DELETE FROM device WHERE id IN (${deviceId},${idemDeviceId});`);
  console.log(`  DELETE FROM sys_user WHERE username LIKE 'load_${RUN_ID}_%';`);

  if (failures > 0) process.exit(1);
}

main().catch(err => {
  console.error('压测脚本异常：', err);
  process.exit(1);
});
