import test from "node:test";
import assert from "node:assert/strict";
import worker,{issueToken,validToken,keyFromPath} from "../src/index.js";
const secret="test-secret-value";
test("signed tokens validate and reject tampering",async()=>{const token=await issueToken(secret);assert.equal(await validToken("Bearer "+token,secret),true);assert.equal(await validToken("Bearer "+token,"wrong"),false);assert.equal(await validToken("Bearer broken",secret),false)});
test("object key parser rejects traversal and system paths",()=>{assert.equal(keyFromPath("/object/photos/a.jpg"),"photos/a.jpg");assert.equal(keyFromPath("/object/"),null);assert.equal(keyFromPath("/object/%2E%2E/private"),null);assert.equal(keyFromPath("/object/.archive/notes.json"),null)});
test("health and login endpoints",async()=>{const env={WORKER_SECRET:secret,BUCKET:{}};assert.equal((await worker.fetch(new Request("https://x/health"),env)).status,200);const login=await worker.fetch(new Request("https://x/auth/login",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({password:secret})}),env);assert.equal(login.status,200);assert.ok((await login.json()).token);const denied=await worker.fetch(new Request("https://x/auth/login",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({password:"bad"})}),env);assert.equal(denied.status,401)});
