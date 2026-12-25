const crypto = require('crypto');
const http = require('http');

const pubKeyB64 =
  'MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDvEDuRIOM3oZPWj9Ukoc5pQklR4PFH6/clnjeFqjDLIgDyQvjxhgqAZQA+E9eD6qu6FsXPmK8djcL+nh3cFHz4pX473jDvO3Sve+8yL3VRQ0n2pRgQ2a01MJsy+WwTZCBYWf0VnLRIvANUoWQgy9vz94q7Va44dg7A1/3ICf+xAwIDAQAB';
const pubPem = '-----BEGIN PUBLIC KEY-----\n' + pubKeyB64.match(/.{1,64}/g).join('\n') + '\n-----END PUBLIC KEY-----';

const aesKey = crypto.randomBytes(16).toString('hex');
const keyEnc = crypto
  .publicEncrypt({ key: pubPem, padding: crypto.constants.RSA_PKCS1_PADDING }, Buffer.from(Buffer.from(aesKey).toString('base64'), 'utf8'))
  .toString('base64');

function encBody(obj) {
  const c = crypto.createCipheriv('aes-256-ecb', Buffer.from(aesKey, 'utf8'), null);
  return Buffer.concat([c.update(JSON.stringify(obj), 'utf8'), c.final()]).toString('base64');
}

function decBody(b64) {
  const d = crypto.createDecipheriv('aes-256-ecb', Buffer.from(aesKey, 'utf8'), null);
  return Buffer.concat([d.update(Buffer.from(b64, 'base64'), null, 'base64'), d.final()]).toString('utf8');
}

function request(method, path, body, headers) {
  return new Promise((resolve, reject) => {
    const payload = body == null ? null : typeof body === 'string' ? body : JSON.stringify(body);
    const req = http.request(
      {
        host: 'localhost',
        port: Number(process.env.PORT || 8098),
        path,
        method,
        headers: Object.assign(
          {
            'Content-Type': 'application/json',
            'User-Agent':
              'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36'
          },
          payload ? { 'Content-Length': Buffer.byteLength(payload) } : {},
          headers || {}
        )
      },
      res => {
        let raw = '';
        res.on('data', d => (raw += d));
        res.on('end', () => {
          let text = raw;
          if (res.headers['encrypt-key']) {
            try {
              text = decBody(raw);
            } catch (e) {
              text = raw;
            }
          }
          let json = null;
          try {
            json = JSON.parse(text);
          } catch (e) {}
          resolve({ status: res.statusCode, json, text });
        });
      }
    );
    req.on('error', reject);
    if (payload) req.write(payload);
    req.end();
  });
}

const CLIENT = 'e5cd7e4891bf95d1d19206ce24a7b32e';

async function login(username, password) {
  const res = await request(
    'POST',
    '/auth/login',
    encBody({ username, password, clientId: CLIENT, grantType: 'password', tenantId: '000000' }),
    { 'encrypt-key': keyEnc, clientid: CLIENT }
  );
  return res.json && res.json.data && res.json.data.access_token;
}

async function get(token, path) {
  return request('GET', path, null, { Authorization: 'Bearer ' + token, clientid: CLIENT });
}

function summary(json) {
  if (!json) return 'non-json';
  if (json.code !== 200) return 'code=' + json.code + ' msg=' + (json.msg || json.message);
  const d = json.data || {};
  const rows = d.list || d.rows || [];
  const ids = rows.map(r => r.id || r.productId || r.memberId || r.orderNo).slice(0, 12);
  return 'total=' + (d.total != null ? d.total : rows.length) + ' ids=' + JSON.stringify(ids);
}

const ENDPOINTS = [
  ['product', '/product/page?pageNum=1&pageSize=50'],
  ['member', '/member/page?pageNum=1&pageSize=50'],
  ['boarding-order', '/boarding/order/page?pageNum=1&pageSize=50'],
  ['boarding-room', '/boarding/room/list'],
  ['live-pet', '/live/pet/page?pageNum=1&pageSize=50'],
  ['live-sale', '/live/sale/page?pageNum=1&pageSize=50'],
  ['service-item', '/service/item/page?pageNum=1&pageSize=50'],
  ['service-order', '/service/order/page?pageNum=1&pageSize=50'],
  ['schedule', '/service/schedule/page?pageNum=1&pageSize=50'],
  ['warehouse', '/warehouse/page?pageNum=1&pageSize=50'],
  ['stock-check', '/stock-check/page?pageNum=1&pageSize=50']
];

(async () => {
  const users = process.argv.slice(2);
  const PWDS = ['666666', '123456', 'Aa123456'];
  for (const name of users) {
    let token = null;
    for (const p of PWDS) {
      token = await login(name, p);
      if (token) {
        console.log('\n===== ' + name + ' (pwd ' + p + ') =====');
        break;
      }
    }
    if (!token) {
      console.log('\n===== ' + name + ' login failed =====');
      continue;
    }
    for (const [label, path] of ENDPOINTS) {
      const r = await get(token, path);
      console.log(label.padEnd(16), summary(r.json));
    }
  }
})();
