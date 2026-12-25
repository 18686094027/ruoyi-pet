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
        port: 8098,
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

(async () => {
  const fs = require('fs');
  const path = require('path');
  const viewsDir = 'D:\\2026\\CC\\plus-ui\\src\\views';
  const users = [
    { username: 'test1', password: '666666' }
  ];

  for (const u of users) {
    const aesKeyLocal = aesKey;
    const loginBody = {
      username: u.username,
      password: u.password,
      clientId: 'e5cd7e4891bf95d1d19206ce24a7b32e',
      grantType: 'password',
      tenantId: '000000'
    };
    const login = await request('POST', '/auth/login', encBody(loginBody), {
      'encrypt-key': keyEnc,
      clientid: 'e5cd7e4891bf95d1d19206ce24a7b32e'
    });
    const token = login.json && login.json.data && login.json.data.access_token;
    console.log('\n===== user:', u.username, 'login code:', login.json && login.json.code, '=====');
    if (!token) {
      console.log(login.text.slice(0, 300));
      continue;
    }

    const routers = await request('GET', '/system/menu/getRouters', null, {
      Authorization: 'Bearer ' + token,
      clientid: 'e5cd7e4891bf95d1d19206ce24a7b32e'
    });
    const data = routers.json && routers.json.data;
    if (!Array.isArray(data)) {
      console.log('routers err', routers.text.slice(0, 300));
      continue;
    }
    console.log('top-level count:', data.length, '|', data.map(r => r.path).join(', '));

    const names = [];
    const comps = [];
    const dup = [];
    const missing = [];
    const walk = (list, parentPath) => {
      list.forEach(r => {
        const full = r.path && r.path.startsWith('/') ? r.path : parentPath + '/' + (r.path || '');
        if (r.name) {
          if (names.includes(r.name)) dup.push(r.name);
          names.push(r.name);
        }
        const c = r.component;
        if (c && typeof c === 'string' && !c.startsWith('ParentView') && !c.startsWith('InnerLink')) {
          comps.push(c);
          const p1 = path.join(viewsDir, c + '.vue');
          const p2 = path.join(viewsDir, c, 'index.vue');
          if (!fs.existsSync(p1) && !fs.existsSync(p2)) missing.push(c);
        }
        if (r.children && r.children.length) walk(r.children, full);
      });
    };
    walk(data, '');
    console.log('route names total:', names.length, '| duplicates:', dup.length ? dup.join(',') : 'none');
    console.log('components:', comps.length, '| missing component files:', missing.length ? missing.join(',') : 'none');

    const probe = await request('GET', '/warehouse/scope', null, {
      Authorization: 'Bearer ' + token,
      clientid: 'e5cd7e4891bf95d1d19206ce24a7b32e'
    });
    console.log('/warehouse/scope =>', probe.json ? JSON.stringify(probe.json).slice(0, 220) : probe.status);
    const cat = await request('GET', '/product-category/list', null, {
      Authorization: 'Bearer ' + token,
      clientid: 'e5cd7e4891bf95d1d19206ce24a7b32e'
    });
    console.log('/product-category/list =>', cat.json ? 'code=' + cat.json.code + ' rows=' + (cat.json.data && cat.json.data.length) + ' msg=' + cat.json.msg : cat.status);
    const prod = await request('GET', '/product/page?pageNum=1&pageSize=5', null, {
      Authorization: 'Bearer ' + token,
      clientid: 'e5cd7e4891bf95d1d19206ce24a7b32e'
    });
    console.log('/product/page =>', prod.json ? 'code=' + prod.json.code + ' total=' + (prod.json.data && prod.json.data.total) : prod.status);
    const pex = await request('GET', '/marketing/points-exchange/page?pageNum=1&pageSize=5', null, {
      Authorization: 'Bearer ' + token,
      clientid: 'e5cd7e4891bf95d1d19206ce24a7b32e'
    });
    console.log('/points-exchange/page =>', pex.json ? 'code=' + pex.json.code + ' msg=' + pex.json.msg : pex.status);
    const page = await request('GET', '/warehouse/page?pageNum=1&pageSize=5', null, {
      Authorization: 'Bearer ' + token,
      clientid: 'e5cd7e4891bf95d1d19206ce24a7b32e'
    });
    const pj = page.json;
    console.log('/warehouse/page =>', pj ? 'code=' + pj.code + ' total=' + (pj.data && pj.data.total) + ' rows=' + (pj.data && pj.data.rows && pj.data.rows.length) : page.status);
  }
})();
