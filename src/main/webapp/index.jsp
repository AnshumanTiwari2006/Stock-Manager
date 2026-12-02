<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.stockman.model.User,com.stockman.util.CSRFUtil,com.stockman.util.Web" %>
<%
    User loggedIn = (User) session.getAttribute("user");
    if (loggedIn != null) { response.sendRedirect(Web.homeFor(loggedIn.getRole())); return; }
    String csrf = CSRFUtil.getHiddenField(request);
    boolean showRegister = request.getAttribute("showRegister") != null || "register".equals(request.getParameter("tab"));
    String info = null;
    if (request.getParameter("disabled") != null) info = "Your account was deactivated by an administrator.";
    if (request.getParameter("loggedout") != null) info = "You have been signed out.";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>StockManager Pro — Enterprise Stock Management Platform</title>
    <meta name="description" content="Enterprise-grade inventory management, order fulfillment, and delivery logistics platform for modern businesses.">
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <style>
        /* Auth Page Enhancements */
        .auth-left-grid {
            position: absolute;
            inset: 0;
            background-image:
                linear-gradient(rgba(99, 102, 241, 0.03) 1px, transparent 1px),
                linear-gradient(90deg, rgba(99, 102, 241, 0.03) 1px, transparent 1px);
            background-size: 60px 60px;
            mask-image: radial-gradient(ellipse 80% 70% at 50% 50%, black 30%, transparent 100%);
            -webkit-mask-image: radial-gradient(ellipse 80% 70% at 50% 50%, black 30%, transparent 100%);
        }

        .auth-stat-row {
            display: flex;
            gap: 1.5rem;
            margin-top: 3.5rem;
            position: relative;
            z-index: 1;
        }

        .auth-stat {
            display: flex;
            flex-direction: column;
        }

        .auth-stat-value {
            font-size: 1.75rem;
            font-weight: 800;
            color: var(--text-primary);
            letter-spacing: -0.03em;
        }

        .auth-stat-label {
            font-size: 0.72rem;
            color: var(--text-muted);
            font-weight: 600;
            text-transform: uppercase;
            letter-spacing: 0.06em;
            margin-top: 0.15rem;
        }

        .auth-trust-bar {
            display: flex;
            gap: 1.25rem;
            margin-top: 2.5rem;
            position: relative;
            z-index: 1;
        }

        .trust-item {
            display: flex;
            align-items: center;
            gap: 0.5rem;
            font-size: 0.76rem;
            color: var(--text-faint);
            font-weight: 500;
        }

        .trust-icon {
            width: 16px;
            height: 16px;
            color: var(--accent-emerald);
        }

        .form-divider {
            display: flex;
            align-items: center;
            gap: 1rem;
            margin: 1.5rem 0;
            color: var(--text-faint);
            font-size: 0.76rem;
            font-weight: 600;
        }

        .form-divider::before,
        .form-divider::after {
            content: '';
            flex: 1;
            height: 1px;
            background: var(--border-default);
        }

        .password-wrap {
            position: relative;
        }

        .password-toggle {
            position: absolute;
            right: 0.75rem;
            top: 50%;
            transform: translateY(-50%);
            background: none;
            border: none;
            cursor: pointer;
            color: var(--text-faint);
            padding: 0.25rem;
            display: flex;
            transition: color 0.15s ease;
        }

        .password-toggle:hover {
            color: var(--text-secondary);
        }

        .strength-meter {
            display: flex;
            gap: 4px;
            margin-top: 0.5rem;
        }

        .strength-bar {
            height: 3px;
            flex: 1;
            border-radius: 2px;
            background: rgba(255,255,255,0.08);
            transition: background 0.3s ease;
        }

        .strength-bar.active.weak   { background: var(--accent-rose); }
        .strength-bar.active.medium { background: var(--accent-amber); }
        .strength-bar.active.strong { background: var(--accent-emerald); }

        .demo-cred {
            text-align: center;
            margin-top: 1.5rem;
            padding: 0.75rem;
            background: rgba(99, 102, 241, 0.06);
            border: 1px solid rgba(99, 102, 241, 0.12);
            border-radius: var(--radius-md);
            font-size: 0.76rem;
            color: var(--text-muted);
        }

        .demo-cred strong {
            color: var(--accent-primary);
            font-weight: 700;
        }

        /* Floating particles */
        .particle {
            position: absolute;
            width: 4px;
            height: 4px;
            border-radius: 50%;
            background: rgba(99, 102, 241, 0.3);
            pointer-events: none;
            z-index: 0;
        }

        .particle:nth-child(1) { top: 15%; left: 20%; width: 3px; height: 3px; animation: float-orb 8s ease-in-out infinite; }
        .particle:nth-child(2) { top: 45%; left: 70%; width: 5px; height: 5px; animation: float-orb 12s ease-in-out infinite 2s; background: rgba(6, 182, 212, 0.25); }
        .particle:nth-child(3) { top: 75%; left: 30%; width: 4px; height: 4px; animation: float-orb 10s ease-in-out infinite 4s; background: rgba(168, 85, 247, 0.2); }
        .particle:nth-child(4) { top: 25%; left: 80%; width: 3px; height: 3px; animation: float-orb 14s ease-in-out infinite 1s; }
        .particle:nth-child(5) { top: 60%; left: 50%; width: 6px; height: 6px; animation: float-orb 9s ease-in-out infinite 3s; background: rgba(16, 185, 129, 0.2); }

        @media (max-width: 900px) {
            .auth-stat-row, .auth-trust-bar {
                display: none;
            }
        }
    </style>
</head>
<body>
<div class="auth-wrap animate-in">
    <!-- Left Branding Panel -->
    <div class="auth-left">
        <div class="auth-left-grid"></div>
        <div class="particle"></div>
        <div class="particle"></div>
        <div class="particle"></div>
        <div class="particle"></div>
        <div class="particle"></div>

        <div class="auth-branding">
            <div class="auth-logo">Stock<span>Manager</span></div>
            <p class="auth-tagline">Enterprise-grade inventory management, order fulfillment, and delivery logistics platform for modern businesses.</p>
            <div class="auth-features" style="margin-top: 2.5rem;">
                <div class="auth-feature">
                    <span class="dot"></span>
                    Real-time inventory tracking with automated low-stock alerts
                </div>
                <div class="auth-feature">
                    <span class="dot"></span>
                    Multi-seller marketplace with product lifecycle management
                </div>
                <div class="auth-feature">
                    <span class="dot"></span>
                    End-to-end order fulfillment with live delivery tracking
                </div>
                <div class="auth-feature">
                    <span class="dot"></span>
                    Role-based access control across 4 dedicated modules
                </div>
            </div>

            <div class="auth-stat-row">
                <div class="auth-stat">
                    <div class="auth-stat-value">4</div>
                    <div class="auth-stat-label">User Modules</div>
                </div>
                <div class="auth-stat">
                    <div class="auth-stat-value">100%</div>
                    <div class="auth-stat-label">Uptime SLA</div>
                </div>
                <div class="auth-stat">
                    <div class="auth-stat-value">24/7</div>
                    <div class="auth-stat-label">Fleet Tracking</div>
                </div>
            </div>

            <div class="auth-trust-bar">
                <div class="trust-item">
                    <svg class="trust-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
                    Enterprise Security
                </div>
                <div class="trust-item">
                    <svg class="trust-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
                    RBAC Enabled
                </div>
            </div>
        </div>
    </div>

    <!-- Right Login/Register Panel -->
    <div class="auth-right">
        <div class="auth-form-wrap">
            <div class="auth-title" id="authTitle">Welcome back</div>
            <p class="auth-subtitle" id="authSubtitle">Sign in to your account to continue</p>

            <!-- Tab Switcher -->
            <div class="tab-switcher" id="tabSwitcher">
                <button class="tab-btn active" onclick="showTab('login')">Sign In</button>
                <button class="tab-btn" onclick="showTab('register')">Create Account</button>
            </div>

            <!-- Error/Success Messages -->
            <% if (request.getAttribute("errorMessage") != null) { %>
                <div class="alert alert-danger"><%= Web.h(request.getAttribute("errorMessage")) %></div>
            <% } %>
            <% if (request.getAttribute("successMessage") != null) { %>
                <div class="alert alert-success"><%= Web.h(request.getAttribute("successMessage")) %></div>
            <% } %>
            <% if (info != null) { %>
                <div class="alert alert-amber"><%= Web.h(info) %></div>
            <% } %>

            <!-- Login Form -->
            <div id="loginForm">
                <form action="login" method="POST" autocomplete="on">
                    <%= csrf %>
                    <div class="form-group">
                        <label class="form-label">Username</label>
                        <div style="position: relative;">
                            <input type="text" name="username" class="form-control" placeholder="Enter your username" required autofocus style="padding-left: 2.5rem;">
                            <svg style="position:absolute; left:0.85rem; top:50%; transform:translateY(-50%); width:16px; height:16px; color:var(--text-faint);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                        </div>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Password</label>
                        <div class="password-wrap">
                            <input type="password" name="password" id="loginPass" class="form-control" placeholder="Enter your password" required style="padding-left: 2.5rem; padding-right: 2.5rem;">
                            <svg style="position:absolute; left:0.85rem; top:50%; transform:translateY(-50%); width:16px; height:16px; color:var(--text-faint);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
                            <button type="button" class="password-toggle" onclick="togglePassword('loginPass', this)">
                                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                            </button>
                        </div>
                    </div>
                    <button type="submit" class="btn btn-primary" style="width:100%; padding: 0.75rem; font-size: 0.88rem;">
                        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><polyline points="10 17 15 12 10 7"/><line x1="15" y1="12" x2="3" y2="12"/></svg>
                        Sign In
                    </button>
                </form>
                <div class="demo-cred">
                    Demo logins (click to fill):<br>
                    <a href="#" class="demo-fill" data-u="admin" data-p="admin123"><strong>admin</strong></a> &middot;
                    <a href="#" class="demo-fill" data-u="seller1" data-p="seller123"><strong>seller1</strong></a> &middot;
                    <a href="#" class="demo-fill" data-u="buyer1" data-p="buyer123"><strong>buyer1</strong></a> &middot;
                    <a href="#" class="demo-fill" data-u="delivery1" data-p="delivery123"><strong>delivery1</strong></a>
                    <div style="margin-top:.35rem; font-size:.7rem;">Passwords: admin123 / seller123 / buyer123 / delivery123</div>
                </div>
            </div>

            <!-- Register Form -->
            <div id="registerForm" style="display:none;">
                <form action="register" method="POST">
                    <%= csrf %>
                    <div class="form-group">
                        <label class="form-label">Username</label>
                        <div style="position: relative;">
                            <input type="text" name="username" class="form-control" placeholder="Letters, numbers, _ (3-50)" required pattern="[A-Za-z0-9_]{3,50}" style="padding-left: 2.5rem;">
                            <svg style="position:absolute; left:0.85rem; top:50%; transform:translateY(-50%); width:16px; height:16px; color:var(--text-faint);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                        </div>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Password</label>
                        <div class="password-wrap">
                            <input type="password" name="password" id="regPass" class="form-control" placeholder="At least 6 characters" required minlength="6" style="padding-left: 2.5rem; padding-right: 2.5rem;" oninput="checkStrength(this.value)">
                            <svg style="position:absolute; left:0.85rem; top:50%; transform:translateY(-50%); width:16px; height:16px; color:var(--text-faint);" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
                            <button type="button" class="password-toggle" onclick="togglePassword('regPass', this)">
                                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                            </button>
                        </div>
                        <div class="strength-meter" id="strengthMeter">
                            <div class="strength-bar"></div>
                            <div class="strength-bar"></div>
                            <div class="strength-bar"></div>
                            <div class="strength-bar"></div>
                        </div>
                    </div>
                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label">Full name</label>
                            <input type="text" name="fullName" class="form-control" placeholder="Your name or shop name" required maxlength="100">
                        </div>
                        <div class="form-group">
                            <label class="form-label">Phone</label>
                            <input type="tel" name="phone" class="form-control" placeholder="10-digit mobile" required pattern="[0-9]{10,15}">
                        </div>
                    </div>
                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label">Email <span style="color:var(--text-faint)">(optional)</span></label>
                            <input type="email" name="email" class="form-control" placeholder="you@example.com" maxlength="100">
                        </div>
                        <div class="form-group">
                            <label class="form-label">City</label>
                            <input type="text" name="city" class="form-control" placeholder="City" maxlength="100">
                        </div>
                    </div>
                    <div class="form-row">
                        <div class="form-group">
                            <label class="form-label">Address <span style="color:var(--text-faint)">(optional)</span></label>
                            <input type="text" name="address" class="form-control" placeholder="House / street" maxlength="255">
                        </div>
                        <div class="form-group">
                            <label class="form-label">Pincode</label>
                            <input type="text" name="pincode" class="form-control" placeholder="6 digits" pattern="[0-9]{6}" maxlength="6">
                        </div>
                    </div>
                    <div class="form-group">
                        <label class="form-label">Register as</label>
                        <div class="role-select">
                            <div class="role-option">
                                <input type="radio" name="role" id="roleSeller" value="seller">
                                <label for="roleSeller">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="margin-bottom:4px;"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>
                                    Seller
                                </label>
                            </div>
                            <div class="role-option">
                                <input type="radio" name="role" id="roleBuyer" value="client" checked>
                                <label for="roleBuyer">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="margin-bottom:4px;"><circle cx="9" cy="21" r="1"/><circle cx="20" cy="21" r="1"/><path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"/></svg>
                                    Buyer
                                </label>
                            </div>
                            <div class="role-option">
                                <input type="radio" name="role" id="roleDelivery" value="delivery_partner">
                                <label for="roleDelivery">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="margin-bottom:4px;"><rect x="1" y="3" width="15" height="13"/><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"/><circle cx="5.5" cy="18.5" r="2.5"/><circle cx="18.5" cy="18.5" r="2.5"/></svg>
                                    Delivery
                                </label>
                            </div>
                        </div>
                    </div>
                    <button type="submit" class="btn btn-primary" style="width:100%; padding: 0.75rem; font-size: 0.88rem;">
                        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="8.5" cy="7" r="4"/><line x1="20" y1="8" x2="20" y2="14"/><line x1="23" y1="11" x2="17" y2="11"/></svg>
                        Create Account
                    </button>
                </form>
            </div>
        </div>
    </div>
</div>

<script>
document.querySelectorAll('.demo-fill').forEach(function (a) {
    a.addEventListener('click', function (e) {
        e.preventDefault();
        showTab('login');
        document.querySelector('#loginForm input[name=username]').value = a.dataset.u;
        document.getElementById('loginPass').value = a.dataset.p;
    });
});
function showTab(tab) {
    const tabs = document.querySelectorAll('.tab-btn');
    tabs[0].classList.toggle('active', tab === 'login');
    tabs[1].classList.toggle('active', tab === 'register');
    document.getElementById('loginForm').style.display = tab === 'login' ? 'block' : 'none';
    document.getElementById('registerForm').style.display = tab === 'register' ? 'block' : 'none';
    document.getElementById('authTitle').textContent = tab === 'login' ? 'Welcome back' : 'Get started';
    document.getElementById('authSubtitle').textContent = tab === 'login'
        ? 'Sign in to your account to continue'
        : 'Create your account and choose your role';
}

function togglePassword(id, btn) {
    const input = document.getElementById(id);
    const isPass = input.type === 'password';
    input.type = isPass ? 'text' : 'password';
    btn.innerHTML = isPass
        ? '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/></svg>'
        : '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>';
}

function checkStrength(val) {
    const bars = document.querySelectorAll('#strengthMeter .strength-bar');
    let strength = 0;
    if (val.length >= 4) strength++;
    if (val.length >= 8) strength++;
    if (/[A-Z]/.test(val) && /[0-9]/.test(val)) strength++;
    if (/[^A-Za-z0-9]/.test(val)) strength++;

    const cls = strength <= 1 ? 'weak' : strength <= 2 ? 'medium' : 'strong';
    bars.forEach((bar, i) => {
        bar.className = 'strength-bar';
        if (i < strength) bar.classList.add('active', cls);
    });
}
<% if (showRegister) { %>showTab('register');<% } %>
</script>
</body>
</html>
