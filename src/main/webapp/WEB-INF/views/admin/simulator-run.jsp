<%@ include file="/WEB-INF/layout/init.jspf" %><%
    int orderId = (Integer) request.getAttribute("orderId");
    String pageTitle = "Simulating order #" + orderId;
    int rider = Web.intParam(request, "rider", 0);
    int speed = Web.intParam(request, "speed", 3);
    if (speed < 1 || speed > 30) speed = 3;
    boolean autoplay = request.getParameter("autoplay") != null;
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-subtitle"><a class="link" href="admin/simulator">&larr; Simulator</a> &middot; <a class="link" href="order?id=<%= orderId %>">Order details</a></div>
        <div class="page-title">Simulating order #<%= orderId %></div>
        <div class="page-subtitle">Each step is done for real as the right person. Open the seller, rider or buyer portal in another browser and watch it change.</div>
    </div>
</div>

<div class="card sim-bar">
    <button class="btn btn-primary" id="playBtn" type="button">Play</button>
    <button class="btn btn-secondary" id="stepBtn" type="button">Next step</button>
    <label class="muted-sm">Speed
        <select id="speed" class="form-control" style="width:auto; display:inline-block">
            <option value="2"<%= sel(speed == 2) %>>2 s</option><option value="3"<%= sel(speed == 3) %>>3 s</option><option value="6"<%= sel(speed == 6) %>>6 s</option><option value="10"<%= sel(speed == 10) %>>10 s</option>
        </select></label>
    <span class="muted-sm" id="simState" style="margin-left:auto">Ready</span>
</div>

<div id="journey"></div>

<div class="card" style="margin-top:1.5rem">
    <div class="card-header"><span class="card-title">Simulation log</span></div>
    <div class="sim-log" id="simLog"><div class="text-muted">Press Play (or Next step) to begin.</div></div>
</div>

<script src="js/journey.js"></script>
<script>
(function () {
    var el = document.getElementById('journey'), logEl = document.getElementById('simLog');
    var playBtn = document.getElementById('playBtn'), stepBtn = document.getElementById('stepBtn'), stateEl = document.getElementById('simState');
    var token = document.querySelector('input[name=_csrf]') ? document.querySelector('input[name=_csrf]').value : '<%= CSRFUtil.getToken(request) %>';
    var data = <%= request.getAttribute("initialJson") %>;
    var playing = false, timer = null, busy = false, firstLog = true;
    Journey.render(el, data);

    function log(msg, err) {
        if (firstLog) { logEl.innerHTML = ''; firstLog = false; }
        var d = document.createElement('div');
        d.className = err ? 'err' : '';
        d.textContent = new Date().toLocaleTimeString() + '  ' + msg;
        logEl.insertBefore(d, logEl.firstChild);
    }
    function setPlaying(p) {
        playing = p;
        playBtn.textContent = p ? 'Pause' : 'Play';
        stateEl.textContent = data.finished ? 'Finished' : (p ? 'Playing...' : 'Paused');
        clearTimeout(timer);
        if (p) timer = setTimeout(step, 600);
    }
    function step() {
        if (busy) return;
        if (data.finished) { setPlaying(false); stateEl.textContent = 'Finished'; return; }
        busy = true;
        var body = new URLSearchParams({action: 'step', id: '<%= orderId %>', rider: '<%= rider %>', _csrf: token});
        fetch('admin/simulator', {method: 'POST', credentials: 'same-origin', body: body})
            .then(function (r) { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); })
            .then(function (res) {
                busy = false;
                log(res.message, !res.ok);
                data = res.journey;
                Journey.render(el, data);
                if (!res.ok || data.finished) { setPlaying(false); stateEl.textContent = data.finished ? 'Finished' : 'Stopped'; return; }
                if (playing) timer = setTimeout(step, parseInt(document.getElementById('speed').value, 10) * 1000);
            })
            .catch(function (e) { busy = false; log('Error: ' + e.message, true); setPlaying(false); });
    }
    playBtn.addEventListener('click', function () { setPlaying(!playing); });
    stepBtn.addEventListener('click', function () { setPlaying(false); step(); });
    if (data.finished) { stateEl.textContent = 'Finished'; playBtn.disabled = true; stepBtn.disabled = true; }
    else if (<%= autoplay %>) { log('Order #<%= orderId %> placed by ' + data.buyer + ' for ' + data.total + (data.saved ? ' (saved ' + data.saved + ' with seller discounts)' : '') + '.'); setPlaying(true); }
})();
</script>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
