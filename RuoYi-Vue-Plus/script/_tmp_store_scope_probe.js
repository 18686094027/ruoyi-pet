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

async function post(token, path, body) {
  return request('POST', path, body, { Authorization: 'Bearer ' + token, clientid: CLIENT });
}

(async () => {
  const uA = { name: 'test', pwd: '666666' };
  const uB = { name: 'test1', pwd: '666666' };
  const tA = await login(uA.name, uA.pwd);
  const tB = await login(uB.name, uB.pwd);
  console.log('login A:', !!tA, 'login B:', !!tB);
  if (!tA || !tB) return;

  for (const [label, tok] of [['A(test)', tA], ['B(test1)', tB]]) {
    const u = await get(tok, '/system/user/list?pageNum=1&pageSize=20');
    console.log(label, 'USER RAW:', u.text.slice(0, 600));

    const p = await get(tok, '/product/page?pageNum=1&pageSize=50');
    console.log(label, 'PRODUCT RAW:', p.text.slice(0, 400));

    const m = await get(tok, '/member/page?pageNum=1&pageSize=50');
    console.log(label, 'MEMBER RAW:', m.text.slice(0, 400));
  }

  const create = await post(tA, '/product', {
    productName: 'SCOPE-PROBE-' + Date.now(),
    productType: 1,
    price: 1.23,
    stock: 1,
    status: 1
  });
  console.log('create product as A =>', create.json && create.json.code, create.json && create.json.msg);

  const pB = await get(tB, '/product/page?pageNum=1&pageSize=50&keyword=SCOPE-PROBE');
  console.log('B sees probe products total=', pB.json && pB.json.data && pB.json.data.total);
})();
