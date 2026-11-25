package Gui;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/** Browser-hosted hospital application used when Swing has no desktop display. */
public final class WebApp {
  private static final int DEFAULT_PORT = 8080;
    private static BrowserHospitalService hospital;

    private WebApp() {
    }

    public static void start() throws IOException {
      start(new BrowserHospitalService());
    }

    public static void start(BrowserHospitalService service) throws IOException {
      hospital = service;
      int requestedPort = Integer.getInteger("hospital.port", DEFAULT_PORT);
      HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", requestedPort), 0);
      int port = server.getAddress().getPort();
        server.createContext("/", WebApp::handleRequest);
        server.createContext("/api/", WebApp::handleApiRequest);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        System.out.println("Hospital GUI is running on port " + port + ".");
        System.out.println("In Codespaces, open the Ports panel, forward port " + port
                + ", and open it in your browser.");
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET");
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        byte[] response = PAGE.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(response);
        }
    }

    private static void handleApiRequest(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            if ("GET".equals(exchange.getRequestMethod()) && "/api/state".equals(path)) {
                sendJson(exchange, 200, "{\"state\":" + hospital.getStateJson() + "}");
                return;
            }
            if (!"POST".equals(exchange.getRequestMethod()) || !path.startsWith("/api/")) {
                exchange.getResponseHeaders().set("Allow", "GET, POST");
                sendJson(exchange, 405, "{\"error\":\"Method not allowed.\"}");
                return;
            }

            byte[] body;
            try (InputStream input = exchange.getRequestBody()) {
                body = input.readNBytes(16_385);
            }
            if (body.length > 16_384) {
                sendJson(exchange, 413, "{\"error\":\"Request body is too large.\"}");
                return;
            }

            String form = new String(body, StandardCharsets.UTF_8);
            String message = hospital.perform(path.substring("/api/".length()), parseForm(form));
            sendJson(exchange, 200, "{\"message\":" + jsonString(message)
                    + ",\"state\":" + hospital.getStateJson() + "}");
        } catch (java.util.NoSuchElementException exception) {
            sendJson(exchange, 409, "{\"error\":" + jsonString(exception.getMessage()) + "}");
        } catch (IllegalArgumentException exception) {
            sendJson(exchange, 400, "{\"error\":" + jsonString(exception.getMessage()) + "}");
        } catch (Exception exception) {
            exception.printStackTrace(System.err);
            sendJson(exchange, 500, "{\"error\":" + jsonString("Operation failed: " + exception.getMessage()) + "}");
        }
    }

    private static Map<String, String> parseForm(String form) {
        Map<String, String> fields = new HashMap<>();
        if (form.isEmpty()) return fields;
        for (String pair : form.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length == 2 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            fields.put(key, value);
        }
        return fields;
    }

    private static String jsonString(String value) {
        if (value == null) return "null";
        StringBuilder json = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"': json.append("\\\""); break;
                case '\\': json.append("\\\\"); break;
                case '\n': json.append("\\n"); break;
                case '\r': json.append("\\r"); break;
                case '\t': json.append("\\t"); break;
                default:
                    if (character < 0x20) json.append(String.format("\\u%04x", (int) character));
                    else json.append(character);
            }
        }
        return json.append('"').toString();
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] response = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, response.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(response);
        }
    }

    private static final String PAGE = """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>Northstar Medical — GUI Preview</title>
              <style>
                :root{font:15px system-ui,sans-serif;color:#151a2d;background:#f4f5f8}
                *{box-sizing:border-box}body{margin:0}header{background:white;padding:18px 28px;border-bottom:1px solid #e3e6ec}
                header strong{font-size:18px;color:#3358e4}header span{float:right;color:#667085}
                nav{display:flex;gap:4px;padding:0 20px;background:white;border-bottom:1px solid #e3e6ec;flex-wrap:wrap}
                nav button{border:0;background:white;padding:16px;color:#4a5163;cursor:pointer;font:inherit}
                nav button.active{color:#3358e4;border-bottom:2px solid #3358e4;font-weight:700}
                main{max-width:1100px;margin:26px auto;padding:0 20px}.page{display:none}.page.active{display:block}
                h1{margin:4px 0 6px;font-size:26px}.muted{color:#7a8296}.card{background:white;border:1px solid #e3e6ec;border-radius:12px;padding:18px;margin:14px 0}
                .lanes,.row{display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:12px}
                label{display:block;font-weight:600;font-size:13px;margin:10px 0 5px}
                input,select{width:100%;padding:10px;border:1px solid #d6dae3;border-radius:7px;background:white}
                button.action{border:0;border-radius:7px;padding:10px 15px;background:#3358e4;color:white;font-weight:600;cursor:pointer;margin:8px 6px 0 0}
                button.secondary{background:#eef0f4;color:#252b3b}table{width:100%;border-collapse:collapse}th,td{text-align:left;padding:9px;border-bottom:1px solid #eef0f4}
                th{font-size:11px;color:#7a8296}#status{position:sticky;bottom:0;background:white;padding:12px 24px;border-top:1px solid #e3e6ec}
                .ok{color:#1b6b35}.err{color:#a12727}.pill{display:inline-block;background:#eaf0ff;color:#3358e4;border-radius:20px;padding:3px 9px;font-size:12px}
                @media(max-width:600px){header span{float:none;display:block;margin-top:8px}}
              </style>
            </head>
            <body>
            <header><strong>✚ Northstar Medical</strong><span>Emergency Operations · SQLite connected</span></header>
            <nav id="tabs"></nav>
            <main>
              <section class="page" id="waiting"><p class="muted">LIVE OPERATIONS</p><h1>Waiting Room</h1>
                <p class="muted">Patients and queues loaded from the hospital database.</p>
                <div class="lanes" id="lanes"></div><button class="action secondary" onclick="render()">Refresh queues</button></section>
              <section class="page" id="intake"><p class="muted">PATIENT SERVICES</p><h1>Patient Intake & Search</h1>
                <div class="row"><div class="card">
                  <h3>Register patient</h3>
                  <label>Patient ID</label><input id="pid" placeholder="P00009">
                  <label>First name</label><input id="first" placeholder="First name">
                  <label>Last name</label><input id="last" placeholder="Last name">
                  <label>Age</label><input id="age" type="number" min="0" max="120">
                  <label>Chief complaint</label><input id="complaint" placeholder="Describe the main concern">
                  <label>Triage level</label><select id="triage"><option value="1">1 — most urgent</option><option value="2">2 — high priority</option><option value="3">3 — standard</option><option value="4">4 — least urgent</option></select>
                  <button class="action" onclick="registerPatient()">Register patient</button>
                </div><div class="card">
                  <h3>Search patient</h3><label>Patient ID</label><input id="searchId" placeholder="P00004">
                  <button class="action" onclick="searchPatient()">Search</button><pre id="searchResult"></pre>
                </div></div></section>
              <section class="page" id="staff"><p class="muted">CLINICAL WORKFLOW</p><h1>Staff & Care</h1>
                <div class="card"><h3>On-duty roster</h3><div id="roster"></div>
                  <label>Minimum seniority</label><select id="seniority"><option>TECH</option><option selected>NURSE</option><option>RESIDENT</option><option>ATTENDING</option></select>
                  <button class="action" onclick="assignNext()">Assign next patient</button>
                </div><div class="card"><h3>Visit care</h3><label>Assigned patient</label><select id="activeVisit"></select>
                  <label>Care description</label><input id="careDescription" placeholder="Describe care provided">
                  <button class="action" onclick="recordCare()">Record care</button><button class="action secondary" onclick="completeVisit()">Complete visit</button>
                </div></section>
              <section class="page" id="navigation"><p class="muted">WAYFINDING</p><h1>Hospital Navigation</h1>
                <div class="card"><p>Routes are calculated from the loaded hospital layout.</p>
                  <label>Start</label><select id="start"></select>
                  <label>Destination</label><select id="destination"></select>
                  <button class="action" onclick="findRoute()">Find route</button><p id="route"></p>
                </div></section>
              <section class="page" id="history"><p class="muted">RECORDS</p><h1>History & Persistence</h1>
                <div class="card"><h3>Care log (newest first)</h3><div id="log"></div>
                  <button class="action secondary" onclick="undoCare()">Undo newest entry</button>
                </div>                <div class="card"><h3>SQLite database</h3>
                  <p>Changes are in memory until saved. Save writes them to <code>data/hospital.db</code>.</p>
                  <button class="action" onclick="saveData()">Save to SQLite</button>
                  <button class="action secondary" onclick="loadData()">Reload from SQLite</button>
                </div></section>
            </main>
            <div id="status">Connecting to the hospital database…</div>
            <script>
              const names=[["Waiting Room","waiting"],["Patient Intake & Search","intake"],["Staff & Care","staff"],["Navigation","navigation"],["History & Persistence","history"]];
              const tabs=document.getElementById("tabs");
              names.forEach(([label,id],i)=>{const b=document.createElement("button");b.textContent=label;b.onclick=()=>show(id,b);if(!i)b.classList.add("active");tabs.appendChild(b)});
              function show(id,button){document.querySelectorAll(".page").forEach(p=>p.classList.remove("active"));document.getElementById(id).classList.add("active");document.querySelectorAll("nav button").forEach(b=>b.classList.remove("active"));(button||[...tabs.children].find(b=>b.textContent===names.find(n=>n[1]===id)[0])).classList.add("active")}
              let data=null;
              function message(text,error=false){const s=document.getElementById("status");s.className=error?"err":"ok";s.textContent=text}
              function esc(value){return String(value??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
              async function request(path,fields={}){try{const response=await fetch(path,{method:"POST",headers:{"Content-Type":"application/x-www-form-urlencoded;charset=UTF-8"},body:new URLSearchParams(fields)});const result=await response.json();if(!response.ok)throw new Error(result.error||"Request failed.");if(result.state)data=result.state;render();message(result.message);return result}catch(error){message(error.message,true);throw error}}
              async function refresh(){try{const response=await fetch("/api/state",{cache:"no-store"});const result=await response.json();if(!response.ok)throw new Error(result.error||"Could not load hospital data.");data=result.state;render();message(`Connected. Layout: ${data.layoutCounts.locations} locations, ${data.layoutCounts.connections} connections.`)}catch(error){message(error.message,true)}}
              function render(){if(!data)return;const patients=data.patients.filter(p=>p.waiting);document.getElementById("lanes").innerHTML=[1,2,3,4].map(level=>{const lane=patients.filter(p=>p.triage===level);return `<div class="card"><h3>Lane ${level} <span class="pill">${lane.length}</span></h3>${lane.map(p=>`<p><b>${esc(p.id)}</b> · ${esc(p.name)}<br><span class="muted">${esc(p.complaint)}</span></p>`).join("")||"<p class=muted>Empty</p>"}</div>`}).join("");document.getElementById("roster").innerHTML="<table><tr><th>ID</th><th>Name</th><th>Seniority</th><th>Load</th></tr>"+data.staff.map(s=>`<tr><td>${esc(s.id)}</td><td>${esc(s.name)}</td><td>${esc(s.role)}</td><td>${s.load}</td></tr>`).join("")+"</table>";document.getElementById("log").innerHTML=data.care.length?data.care.map((r,i)=>`<p>${data.care.length-i}. <b>${esc(r.patient)}</b> — ${esc(r.care)} <span class=muted>(${esc(r.timestamp)} · ${esc(r.by||"")})</span></p>`).join(""):"<p class=muted>No care entries.</p>";const active=document.getElementById("activeVisit"),selected=active.value;active.innerHTML=data.active.map(a=>{const p=data.patients.find(x=>x.id===a.patientId),s=data.staff.find(x=>x.id===a.staffId);return `<option value="${esc(a.patientId)}">${esc(a.patientId)} · ${esc(p?p.name:"")} — ${esc(s?s.name:"")}</option>`}).join("")||"<option value=''>No assigned patients</option>";if(data.active.some(a=>a.patientId===selected))active.value=selected;for(const id of ["start","destination"]){const select=document.getElementById(id),old=select.value;select.innerHTML=data.locations.map(l=>`<option value="${esc(l)}">${esc(l)}</option>`).join("");if(data.locations.includes(old))select.value=old}}
              async function registerPatient(){const fields={id:document.getElementById("pid").value,first:document.getElementById("first").value,last:document.getElementById("last").value,age:document.getElementById("age").value,complaint:document.getElementById("complaint").value,triage:document.getElementById("triage").value};await request("/api/register",fields);["pid","first","last","age","complaint"].forEach(x=>document.getElementById(x).value="")}
              function searchPatient(){const id=document.getElementById("searchId").value.trim().toUpperCase(),p=data?.patients.find(x=>x.id===id),area=document.getElementById("searchResult");area.textContent=p?JSON.stringify(p,null,2):"No patient found with ID "+id+".";message(p?"Found patient "+id+".":"No patient found with ID "+id+".",!p)}
              async function assignNext(){await request("/api/assign",{seniority:document.getElementById("seniority").value})}
              async function recordCare(){const patient=document.getElementById("activeVisit").value,care=document.getElementById("careDescription").value.trim();await request("/api/care",{patient,care});document.getElementById("careDescription").value=""}
              async function completeVisit(){await request("/api/complete",{patient:document.getElementById("activeVisit").value})}
              async function undoCare(){await request("/api/undo")}
              async function findRoute(){const result=await request("/api/route",{start:document.getElementById("start").value,destination:document.getElementById("destination").value});document.getElementById("route").textContent=result.message}
              async function saveData(){await request("/api/save")}
              async function loadData(){await request("/api/reload")}
              refresh();
            </script>
            </body>
            </html>
            """;
}
