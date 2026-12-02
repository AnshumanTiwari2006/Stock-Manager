/*
 * Journey component: draws the end-to-end life of an order from JSON
 * (served by /journey?id=N&json=1 or returned by the simulator step).
 * Used by journey.jsp and admin/simulator-run.jsp.
 */
(function () {
    function esc(s) {
        return s == null ? '' : String(s).replace(/[&<>"']/g, function (c) {
            return {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c];
        });
    }
    var ICON = {
        store: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l1-5h16l1 5"/><path d="M4 9v11h16V9"/><path d="M9 20v-6h6v6"/></svg>',
        home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>',
        bike: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="5.5" cy="17.5" r="3.5"/><circle cx="18.5" cy="17.5" r="3.5"/><path d="M15 6h3l3 7"/><path d="M5.5 17.5L9 10h6l3.5 7.5"/><rect x="8" y="5" width="5" height="4" rx="1"/></svg>',
        check: '&#10003;'
    };
    var ROLE = {client: 'Buyer', seller: 'Seller', admin: 'Admin', delivery_partner: 'Rider'};

    function render(el, d) {
        if (!d) { el.innerHTML = '<div class="alert alert-danger">Order not found.</div>'; return; }
        var cur = d.stage, actingRole = (cur >= 0 && cur < d.stages.length) ? d.stages[cur].role : null;
        var h = '';

        // ---- header ----
        h += '<div class="jr-head card">'
           + '<div><div class="jr-title">Order #' + d.id + ' <span class="badge ' + badgeClass(d.status) + '">' + esc(d.statusLabel) + '</span></div>'
           + '<div class="muted-sm">Tracking ' + esc(d.tracking) + ' &middot; ' + esc(d.buyer) + ' &middot; ' + esc(d.address) + '</div></div>'
           + '<div class="jr-money"><div class="fw-800">' + esc(d.total) + '</div>'
           + (d.saved ? '<div class="text-success muted-sm">Discount saved ' + esc(d.saved) + '</div>' : '')
           + (d.cod && !d.finished ? '<div class="cod muted-sm">Cash to collect ' + esc(d.cod) + '</div>' : '') + '</div></div>';

        if (d.cancelled) h += '<div class="alert alert-danger">Cancelled' + (d.cancelReason ? ': ' + esc(d.cancelReason) : '') + '. Stock went back to the sellers.</div>';
        if (d.returned) h += '<div class="alert alert-amber">Delivered, then returned and refunded. Stock went back to the sellers.</div>';

        // ---- route strip (the "mimic") ----
        var sellerNames = d.sellers.map(function (s) { return s.name; }).join(' + ');
        var sellerCity = d.sellers.length ? d.sellers[0].city : '';
        h += '<div class="card jr-route-card"><div class="jr-route' + (d.moving ? ' moving' : '') + (cur === 7 ? ' ofd' : '') + (d.finished && !d.cancelled ? ' arrived' : '') + '">'
           + '<div class="jr-pin left"><div class="jr-pin-ico">' + ICON.store + '</div><div class="jr-pin-label">' + esc(sellerNames) + '<span>' + esc(sellerCity) + '</span></div></div>'
           + '<div class="jr-road"><div class="jr-road-fill" style="width:' + d.progress + '%"></div>'
           + '<div class="jr-rider" style="left:' + d.progress + '%" title="' + esc(d.rider || 'No rider yet') + '">' + ICON.bike
           + '<div class="jr-rider-name">' + esc(d.rider || (cur <= 3 && !d.cancelled ? 'waiting for rider' : '')) + '</div></div></div>'
           + '<div class="jr-pin right"><div class="jr-pin-ico">' + ICON.home + '</div><div class="jr-pin-label">' + esc(d.buyer) + '<span>' + esc(d.buyerCity) + '</span></div></div>'
           + '</div><div class="jr-now">' + nowText(d) + '</div></div>';

        // ---- stage nodes ----
        h += '<div class="jr-nodes">';
        d.stages.forEach(function (s, i) {
            h += '<div class="jr-node ' + s.state + ' role-' + s.role + '">'
               + '<div class="jr-dot">' + (s.state === 'done' ? ICON.check : (i + 1)) + '</div>'
               + '<div class="jr-node-body"><div class="jr-node-title">' + esc(s.title) + '</div>'
               + '<span class="jr-role">' + esc(ROLE[s.role]) + '</span>'
               + (s.who ? '<div class="jr-who">' + esc(s.who) + '</div>' : '')
               + (s.time ? '<div class="jr-time">' + esc(s.time) + '</div>' : (s.state === 'current' ? '<div class="jr-time jr-live">up next</div>' : ''))
               + (s.detail ? '<div class="jr-detail">' + esc(s.detail) + '</div>' : '')
               + '</div></div>';
        });
        h += '</div>';

        // ---- what each portal shows ----
        h += '<div class="jr-section-title">What each portal shows right now</div><div class="jr-views">';
        ['client', 'seller', 'admin', 'delivery_partner'].forEach(function (r) {
            var v = d.views[r];
            h += '<div class="jr-view role-' + r + (r === actingRole && !d.finished ? ' acting' : '') + '">'
               + '<div class="jr-view-head"><span class="jr-role">' + ROLE[r] + ' portal</span>' + (r === actingRole && !d.finished ? '<span class="jr-turn">their turn</span>' : '') + '</div>'
               + '<div class="jr-view-page">' + esc(v.page) + '</div><div class="jr-view-text">' + esc(v.text) + '</div>'
               + (v.action ? '<div class="jr-view-action">' + esc(v.action) + '</div>' : '') + '</div>';
        });
        h += '</div>';

        // ---- items + events ----
        h += '<div class="grid-2" style="margin-top:1.5rem"><div class="card"><div class="card-header"><span class="card-title">Items, prices &amp; seller discounts</span></div><div class="table-wrap"><table>'
           + '<thead><tr><th>Product</th><th>Seller</th><th>Qty</th><th>Price</th><th>Packed</th></tr></thead><tbody>';
        d.items.forEach(function (it) {
            h += '<tr><td class="fw-600">' + esc(it.name) + '</td><td>' + esc(it.seller) + '</td><td>' + it.qty + '</td><td class="nowrap">'
               + (it.discount > 0 ? '<s class="text-muted">' + esc(it.listPrice) + '</s> ' + esc(it.unitPrice) + ' <span class="badge badge-green">-' + it.discount + '%</span>' : esc(it.unitPrice))
               + '</td><td>' + (it.packed ? '<span class="badge badge-green">Yes</span>' : '<span class="badge badge-amber">Not yet</span>') + '</td></tr>';
        });
        h += '</tbody></table></div></div>';
        h += '<div class="card"><div class="card-header"><span class="card-title">Live activity</span><span class="muted-sm">newest first</span></div><ul class="vtimeline">';
        d.events.forEach(function (e) {
            h += '<li><div class="vt-title">' + esc(e.title) + (e.roleLabel ? ' <span class="jr-role role-' + esc(e.role) + '">' + esc(e.roleLabel) + '</span>' : '') + '</div>'
               + '<div class="vt-meta">' + esc(e.time) + (e.by ? ' &middot; ' + esc(e.by) : '') + '</div>'
               + (e.note ? '<div class="vt-note">' + esc(e.note) + '</div>' : '') + '</li>';
        });
        h += '</ul></div></div>';

        el.innerHTML = h;
    }

    function nowText(d) {
        if (d.cancelled) return 'This order was cancelled.';
        switch (d.stage) {
            case 2: return 'Waiting for the seller to pack the parcel.';
            case 3: return 'Parcel is packed. Waiting for the admin to assign a rider.';
            case 4: return 'A rider has the job and needs to accept it.';
            case 5: return (d.rider || 'Rider') + ' is riding to the seller to pick up the parcel.';
            case 6: return 'Parcel picked up. ' + (d.rider || 'Rider') + ' is about to start the delivery.';
            case 7: return (d.rider || 'Rider') + ' is on the way to ' + d.buyer + (d.cod ? ' (collect ' + d.cod + ' cash)' : '') + '.';
            default: return d.returned ? 'Order returned and refunded.' : 'Delivered to ' + d.buyer + '.';
        }
    }

    function badgeClass(s) {
        if (s === 'delivered') return 'badge-green';
        if (s === 'cancelled' || s === 'returned') return 'badge-red';
        if (s === 'picked_up' || s === 'out_for_delivery' || s === 'in_transit') return 'badge-blue';
        if (s === 'processing' || s === 'assigned') return 'badge-accepted';
        return 'badge-amber';
    }

    /** Re-draws every few seconds until the order is finished. */
    function poll(el, url, first, onUpdate) {
        var last = JSON.stringify(first);
        render(el, first);
        if (first && first.finished) return;
        var timer = setInterval(function () {
            fetch(url, {credentials: 'same-origin', headers: {'Accept': 'application/json'}})
                .then(function (r) { return r.ok ? r.json() : null; })
                .then(function (d) {
                    if (!d) return;
                    var s = JSON.stringify(d);
                    if (s !== last) { last = s; render(el, d); if (onUpdate) onUpdate(d); }
                    if (d.finished) clearInterval(timer);
                })
                .catch(function () {});
        }, 4000);
    }

    window.Journey = {render: render, poll: poll, esc: esc};
})();
