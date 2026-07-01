const state = {
    token: localStorage.getItem("emsToken") || "",
    authMode: "login",
    currentUser: null,
    users: [],
    myProfile: null,
    employees: [],
    departments: [],
    visibleEmployees: [],
    chatUsers: [],
    selectedChatUserId: null,
    mediaRecorder: null,
    recordedChunks: [],
    isRecording: false,
    payrollNotes: JSON.parse(localStorage.getItem("emsPayrollNotes") || "{}"),
    theme: localStorage.getItem("emsTheme") || "light",
    chartInstance: null
};

document.addEventListener("DOMContentLoaded", () => {
    document.documentElement.setAttribute("data-theme", state.theme);
    bindEvents();
    refreshIcons();

    if (state.token) {
        showDashboard();
        loadInitialData();
    } else {
        showAuth();
    }
});

function bindEvents() {
    document.getElementById("themeToggle")?.addEventListener("click", toggleTheme);

    document.querySelectorAll("[data-auth-mode]").forEach((button) => {
        button.addEventListener("click", () => setAuthMode(button));
    });

    document.querySelectorAll("[data-section]").forEach((button) => {
        button.addEventListener("click", () => openSection(button.dataset.section));
    });

    document.getElementById("notificationBtn")?.addEventListener("click", () => {
        document.getElementById("notificationsPanel")?.classList.toggle("open");
    });

    document.getElementById("authForm")?.addEventListener("submit", handleAuth);
    document.getElementById("logoutButton")?.addEventListener("click", logout);
    document.getElementById("searchInput")?.addEventListener("input", handleSearch);
    document.getElementById("departmentForm")?.addEventListener("submit", handleDepartmentCreate);
    document.getElementById("leaveRequestForm")?.addEventListener("submit", handleLeaveRequest);
    document.getElementById("profileForm")?.addEventListener("submit", handleProfileUpdate);
    document.getElementById("openEmployeeModal")?.addEventListener("click", openEmployeeModal);
    document.getElementById("employeeForm")?.addEventListener("submit", handleEmployeeCreate);
    document.getElementById("assignAdminForm")?.addEventListener("submit", handleAssignAdmin);
    document.getElementById("chatForm")?.addEventListener("submit", handleSendChatMessage);
    document.getElementById("aiGuideForm")?.addEventListener("submit", handleAskAiGuide);

    document.getElementById("chatUserSearchInput")?.addEventListener("input", (e) => {
        renderChatUsers(e.target.value.trim());
    });

    document.getElementById("voiceMessageButton")?.addEventListener("click", handleVoiceMessage);

    document.getElementById("fileMessageButton")?.addEventListener("click", () => {
        document.getElementById("chatFileInput")?.click();
    });

    document.getElementById("chatFileInput")?.addEventListener("change", handleFileMessage);

    document.getElementById("closeEmployeeModal")?.addEventListener("click", () => {
        document.getElementById("employeeModal")?.close();
    });
}

function toggleTheme() {
    state.theme = state.theme === "light" ? "dark" : "light";
    document.documentElement.setAttribute("data-theme", state.theme);
    localStorage.setItem("emsTheme", state.theme);

    if (state.chartInstance) {
        renderChart();
    }

    refreshIcons();
}

function setAuthMode(button) {
    state.authMode = button.dataset.authMode;

    document.querySelectorAll("[data-auth-mode]").forEach((b) => b.classList.remove("active"));
    button.classList.add("active");

    document.getElementById("roleField")?.classList.toggle("hidden", state.authMode !== "register");
    document.getElementById("authSubmitText").textContent =
        state.authMode === "register" ? "Create Account" : "Login";

    document.getElementById("authMessage").textContent = "";
}

function openSection(section) {
    document.querySelectorAll("[data-section]").forEach((b) => b.classList.remove("active"));
    document.querySelector(`[data-section="${section}"]`)?.classList.add("active");

    document.querySelectorAll("[data-view]").forEach((panel) => {
        panel.classList.add("hidden");
        panel.style.animation = "none";
        panel.offsetHeight;
        panel.style.animation = null;
    });

    document.querySelectorAll(`[data-view="${section}"]`).forEach((panel) => {
        panel.classList.remove("hidden");
    });

    document.getElementById("searchInput").value = "";

    const chatSearch = document.getElementById("chatUserSearchInput");

    if (chatSearch) {
        chatSearch.value = "";
    }

    loadSectionData(section);
    refreshIcons();
}

async function handleAuth(e) {
    e.preventDefault();

    const message = document.getElementById("authMessage");
    message.textContent = "";

    const payload = {
        username: document.getElementById("usernameInput").value.trim(),
        password: document.getElementById("passwordInput").value
    };

    if (!payload.username || !payload.password) {
        message.textContent = "Username and password are required.";
        return;
    }

    try {
        if (state.authMode === "register") {
            const selectedRole = document.getElementById("roleInput")?.value || "EMPLOYEE";

            const res = await apiFetch("/auth/register", {
                method: "POST",
                body: JSON.stringify({
                    ...payload,
                    role: selectedRole
                })
            }, false);

            showToast(res?.message || "Registration successful. Pending approval.");
            document.querySelector("[data-auth-mode='login']")?.click();
            return;
        }

        const token = await apiFetch("/auth/login", {
            method: "POST",
            body: JSON.stringify(payload)
        }, false, "text");

        state.token = token;
        localStorage.setItem("emsToken", token);

        showDashboard();
        await loadInitialData();

    } catch (err) {
        message.textContent = cleanErrorMessage(err.message);
    }
}

async function loadInitialData() {
    try {
        state.currentUser = await apiFetch("/auth/me");

        document.getElementById("sidebarUsername").textContent = state.currentUser.username;
        document.getElementById("sidebarRole").textContent = state.currentUser.role;
        document.getElementById("sidebarAvatar").textContent =
            state.currentUser.username.charAt(0).toUpperCase();

        enforceRBAC();
        setDefaultSection();

        await Promise.allSettled([
            loadDepartments(),
            loadNotifications(),
            canViewEmployees() ? loadEmployees() : Promise.resolve(),
            ["ADMIN", "MANAGER"].includes(state.currentUser.role) ? loadPendingApprovals() : Promise.resolve(),
            ["ADMIN", "MANAGER"].includes(state.currentUser.role) ? loadUsers() : Promise.resolve(),
            loadMyProfileSafe()
        ]);

        renderMetrics();
        renderChart();
        refreshIcons();

    } catch (e) {
        if (e.status === 401 || e.status === 403) {
            logout();
        } else {
            showToast(cleanErrorMessage(e.message));
        }
    }
}

async function loadMyProfileSafe() {
    try {
        await loadMyProfile();
    } catch {
        // Some accounts may not have employee profile.
    }
}

function enforceRBAC() {
    const role = state.currentUser?.role;

    document.querySelectorAll(
        ".rbac-admin, .rbac-manager, .rbac-hr, .rbac-employee, .rbac-workforce, .rbac-view-employees, .rbac-view-departments, .rbac-system, .rbac-approvals, .rbac-employee-manager, .rbac-leave-approver, .rbac-leave-requester, .rbac-payroll, .rbac-attendance"
    ).forEach((el) => el.classList.add("hidden"));

    if (role === "ADMIN") {
        document.querySelectorAll(
            ".rbac-admin, .rbac-workforce, .rbac-view-employees, .rbac-view-departments, .rbac-system, .rbac-approvals, .rbac-employee-manager, .rbac-leave-approver, .rbac-leave-requester, .rbac-payroll, .rbac-attendance"
        ).forEach((el) => el.classList.remove("hidden"));
    }

    if (role === "MANAGER") {
        document.querySelectorAll(
            ".rbac-manager, .rbac-workforce, .rbac-view-employees, .rbac-view-departments, .rbac-system, .rbac-approvals, .rbac-employee-manager, .rbac-leave-approver, .rbac-leave-requester, .rbac-payroll, .rbac-attendance"
        ).forEach((el) => el.classList.remove("hidden"));
    }

    if (role === "HR") {
        document.querySelectorAll(
            ".rbac-hr, .rbac-workforce, .rbac-view-employees, .rbac-view-departments, .rbac-employee-manager, .rbac-leave-approver, .rbac-leave-requester, .rbac-payroll, .rbac-attendance"
        ).forEach((el) => el.classList.remove("hidden"));
    }

    if (role === "EMPLOYEE") {
        document.querySelectorAll(
            ".rbac-employee, .rbac-workforce, .rbac-leave-requester"
        ).forEach((el) => el.classList.remove("hidden"));
    }
}

function setDefaultSection() {
    let section = "overview";

    if (state.currentUser?.role === "EMPLOYEE") {
        section = "profile";
    }

    document.querySelectorAll("[data-section]").forEach((button) => button.classList.remove("active"));
    document.querySelectorAll("[data-view]").forEach((panel) => panel.classList.add("hidden"));

    document.querySelector(`[data-section="${section}"]`)?.classList.add("active");
    document.querySelectorAll(`[data-view="${section}"]`).forEach((panel) => panel.classList.remove("hidden"));
}

function loadSectionData(section) {
    if (section === "payroll" && canViewPayroll()) {
        loadPayroll();
    }

    if (section === "attendance" && canViewEmployees()) {
        loadAttendance();
    }

    if (section === "leave" && ["ADMIN", "MANAGER", "HR"].includes(state.currentUser?.role)) {
        loadLeaveApprovals();
    }

    if (section === "my-leave") {
        loadMyLeave();
    }

    if (section === "profile") {
        loadMyProfileSafe();
    }

    if (section === "departments") {
        loadDepartments();
    }

    if (section === "users") {
        loadUsers();
    }

    if (section === "messages") {
        loadChatUsers();
    }
}

function canViewEmployees() {
    return ["ADMIN", "MANAGER", "HR"].includes(state.currentUser?.role);
}

function canViewPayroll() {
    return ["ADMIN", "MANAGER", "HR"].includes(state.currentUser?.role);
}

async function loadEmployees() {
    if (!canViewEmployees()) {
        return;
    }

    state.employees = await apiFetch("/employees");
    state.visibleEmployees = state.employees;
    renderEmployees();
}

async function loadMyProfile() {
    const profile = await apiFetch("/employees/me");
    state.myProfile = profile;
    renderMyProfile();
}

function renderMyProfile() {
    const p = state.myProfile;

    if (!p) {
        return;
    }

    setText("myFullName", p.fullName || `${p.firstName || ""} ${p.lastName || ""}`.trim() || "-");
    setText("myAge", p.age ?? "-");
    setText("myEmail", p.email || "-");
    setText("myPhone", p.phoneNumber || "-");
    setText("mySalary", formatMoney(p.salary));
    setText("myBonus", formatMoney(p.pendingBonus));
    setText("myDeduction", formatMoney(p.pendingDeduction));
    setText("myNetSalary", formatMoney(p.netSalary));
    setText("myCurrentProject", p.currentProject || "-");
    setText("myAccountJoinDate", formatDate(p.accountJoinDate));
    setText("myDepartmentJoinDate", formatDate(p.departmentJoinDate));

    setValue("profileFirstName", p.firstName || "");
    setValue("profileLastName", p.lastName || "");
    setValue("profileEmail", p.email || "");
    setValue("profileAge", p.age ?? "");
    setValue("profilePhone", p.phoneNumber || "");
    setValue("profileDetails", p.profileDetails || "");
}

function renderEmployees() {
    const tbody = document.getElementById("employeeTableBody");

    if (!tbody) {
        return;
    }

    tbody.innerHTML = "";

    state.visibleEmployees.forEach((employee) => {
        const tr = document.createElement("tr");

        const canMove = ["ADMIN", "MANAGER", "HR"].includes(state.currentUser.role);

        const departmentOptions = state.departments
            .filter((department) => department.name !== "Approved Accounts")
            .map((department) => {
                const selected = employee.department?.id === department.id ? "selected" : "";
                return `<option value="${department.id}" ${selected}>${escapeHtml(department.name)}</option>`;
            })
            .join("");

        tr.innerHTML = `
            <td>
                <div class="person-cell">
                    <div class="avatar">${escapeHtml(employee.firstName || "?").charAt(0)}</div>
                    <div>
                        <strong>${escapeHtml(employee.firstName || "")} ${escapeHtml(employee.lastName || "")}</strong>
                    </div>
                </div>
            </td>

            <td>${escapeHtml(employee.email || "-")}</td>
            <td>${employee.department ? escapeHtml(employee.department.name) : "-"}</td>
            <td>${employee.age ?? "-"}</td>
            <td>${escapeHtml(employee.currentProject || "-")}</td>
            <td>${formatDate(employee.departmentJoinDate)}</td>

            <td>
                <div class="action-row">
                    ${
            canMove
                ? `
                                <select id="moveDepartment-${employee.id}" class="small-select">
                                    ${departmentOptions}
                                </select>

                                <button class="ghost-button" onclick="moveEmployeeDepartment(${employee.id})">
                                    Move
                                </button>
                              `
                : ""
        }

                    ${
            canViewEmployees()
                ? `<button class="ghost-button danger-button" onclick="deleteEmployee(${employee.id})">Delete</button>`
                : "-"
        }
                </div>
            </td>
        `;

        tbody.appendChild(tr);
    });
}

async function moveEmployeeDepartment(employeeId) {
    const select = document.getElementById(`moveDepartment-${employeeId}`);

    if (!select || !select.value) {
        showToast("Choose a department first.");
        return;
    }

    try {
        await apiFetch(`/departments/employees/${employeeId}/move/${select.value}`, {
            method: "PATCH"
        });

        showToast("Employee moved to new department.");

        await loadEmployees();
        await loadDepartments();
        renderMetrics();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function loadDepartments() {
    state.departments = await apiFetch("/departments");
    populateDepartmentSelect();
    renderDepartments();
}

function renderDepartments(term = "") {
    const container = document.getElementById("departmentList");

    if (!container) {
        return;
    }

    const filtered = term
        ? state.departments.filter((d) =>
            `${d.name || ""} ${d.assignedHrUsername || ""}`.toLowerCase().includes(term.toLowerCase())
        )
        : state.departments;

    container.innerHTML = filtered.length ? "" : `<p class="muted">No departments found.</p>`;

    filtered.forEach((department) => {
        const isApproved =
            department.approvedAccountsDepartment === true ||
            department.name === "Approved Accounts";

        const canManagerEdit = state.currentUser?.role === "MANAGER" && !isApproved;

        container.innerHTML += `
            <div class="department-card">
                <div class="department-card-main" onclick="toggleDepartmentDetails(${department.id})">
                    <div>
                        <strong>${escapeHtml(department.name || "-")}</strong>
                        <small>${isApproved ? "Temporary approved users storage" : "Company department"}</small>
                    </div>

                    <div class="action-row" onclick="event.stopPropagation()">
                        ${canManagerEdit ? `
                            <button class="ghost-button" onclick="promptDepartmentBudget(${department.id})">Budget</button>
                            <button class="ghost-button danger-button" onclick="deleteDepartment(${department.id})">Delete</button>
                        ` : ""}
                    </div>
                </div>

                <div class="department-details hidden" id="departmentDetails-${department.id}">
                    <div class="employee-summary-grid">
                        <article class="info-card">
                            <p>Budget</p>
                            <strong>${isApproved ? "No budget" : formatMoney(department.budget)}</strong>
                        </article>

                        <article class="info-card">
                            <p>Assigned HR</p>
                            <strong>${isApproved ? "No HR" : escapeHtml(department.assignedHrUsername || "Not assigned")}</strong>
                        </article>

                        <article class="info-card">
                            <p>Employees</p>
                            <strong>${department.employeeCount ?? 0}</strong>
                        </article>

                        <article class="info-card">
                            <p>Type</p>
                            <strong>${isApproved ? "System" : "Normal"}</strong>
                        </article>
                    </div>
                </div>
            </div>
        `;
    });

    refreshIcons();
}

function toggleDepartmentDetails(id) {
    document.getElementById(`departmentDetails-${id}`)?.classList.toggle("hidden");
}

function populateDepartmentSelect() {
    const select = document.getElementById("employeeDepartment");

    if (!select) {
        return;
    }

    select.innerHTML = `<option value="">Unassigned</option>`;

    state.departments
        .filter((department) => department.name !== "Approved Accounts")
        .forEach((department) => {
            select.innerHTML += `<option value="${department.id}">${escapeHtml(department.name)}</option>`;
        });
}

async function handleDepartmentCreate(e) {
    e.preventDefault();

    const name = document.getElementById("departmentNameInput").value.trim();
    const budget = Number(document.getElementById("departmentBudgetInput").value || 0);

    if (!name) {
        return;
    }

    try {
        await apiFetch("/departments", {
            method: "POST",
            body: JSON.stringify({ name, budget })
        });

        document.getElementById("departmentNameInput").value = "";
        document.getElementById("departmentBudgetInput").value = "";

        showToast("Department created");
        await loadDepartments();
        renderMetrics();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function promptDepartmentBudget(id) {
    const amountText = prompt("Enter new department budget");

    if (amountText === null) {
        return;
    }

    const budget = Number(amountText);

    if (!Number.isFinite(budget) || budget < 0) {
        showToast("Enter a valid budget");
        return;
    }

    try {
        await apiFetch(`/departments/${id}/budget`, {
            method: "PATCH",
            body: JSON.stringify({ budget })
        });

        showToast("Budget updated");
        await loadDepartments();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function deleteDepartment(id) {
    const confirmed = confirm("Delete this department? Make sure it has no employees first.");

    if (!confirmed) {
        return;
    }

    try {
        await apiFetch(`/departments/${id}`, {
            method: "DELETE"
        }, true, "text");

        showToast("Department deleted");
        await loadDepartments();
        renderMetrics();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function loadPendingApprovals() {
    if (!["ADMIN", "MANAGER"].includes(state.currentUser?.role)) {
        return;
    }

    const pendings = await apiFetch("/auth/pending");
    const container = document.getElementById("pendingAccountsList");

    if (!container) {
        return;
    }

    container.innerHTML = pendings.length ? "" : `<p class="muted">No pending accounts.</p>`;

    pendings.forEach((pendingUser) => {
        container.innerHTML += `
            <div class="list-row">
                <div>
                    <strong>${escapeHtml(pendingUser.username)}</strong>
                    <small>${escapeHtml(pendingUser.role)} - ${escapeHtml(pendingUser.status)}</small>
                </div>

                <div class="action-row">
                    <button class="primary-button" onclick="updateUserStatus(${pendingUser.id}, 'ACTIVE')">Approve</button>
                    <button class="ghost-button" onclick="updateUserStatus(${pendingUser.id}, 'REJECTED')">Reject</button>
                </div>
            </div>
        `;
    });
}

async function loadUsers() {
    if (!["ADMIN", "MANAGER"].includes(state.currentUser?.role)) {
        return;
    }

    try {
        state.users = await apiFetch("/auth/users");
        renderUsers();
        populateAssignAdminSelect();
    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

function renderUsers(term = "") {
    const tbody = document.getElementById("usersTableBody");

    if (!tbody) {
        return;
    }

    const filtered = term
        ? state.users.filter((u) =>
            `${u.username || ""} ${u.role || ""} ${u.status || ""} ${u.departmentName || ""}`.toLowerCase().includes(term.toLowerCase())
        )
        : state.users;

    tbody.innerHTML = "";

    filtered.forEach((user) => {
        const canDeleteAdmin = state.currentUser.role === "MANAGER" && user.role === "ADMIN";
        const canDeleteUser = state.currentUser.role === "MANAGER" && user.role !== "MANAGER";

        const tr = document.createElement("tr");

        tr.innerHTML = `
            <td>${escapeHtml(user.username || "-")}</td>
            <td>${escapeHtml(user.role || "-")}</td>
            <td>${escapeHtml(user.status || "-")}</td>
            <td>${formatMoney(user.salary)}</td>
            <td>${escapeHtml(user.departmentName || "-")}</td>
            <td>${user.age ?? "-"}</td>
            <td>${escapeHtml(user.currentProject || "-")}</td>
            <td>${formatDate(user.accountJoinDate)}</td>
            <td>${formatDate(user.departmentJoinDate)}</td>
            <td>
                ${canDeleteAdmin
            ? `<button class="ghost-button danger-button" onclick="deleteAdmin(${user.userId})">Delete Admin</button>`
            : canDeleteUser
                ? `<button class="ghost-button danger-button" onclick="deleteSystemUser(${user.userId})">Delete User</button>`
                : "-"}
            </td>
        `;

        tbody.appendChild(tr);
    });
}

function populateAssignAdminSelect() {
    const select = document.getElementById("assignAdminSelect");

    if (!select) {
        return;
    }

    const candidates = state.users.filter((u) => u.role !== "MANAGER" && u.status === "ACTIVE");

    select.innerHTML = candidates.length
        ? ""
        : `<option value="">No active users</option>`;

    candidates.forEach((u) => {
        select.innerHTML += `<option value="${u.userId}">${escapeHtml(u.username)} (${escapeHtml(u.role)})</option>`;
    });
}

async function handleAssignAdmin(e) {
    e.preventDefault();

    const id = document.getElementById("assignAdminSelect").value;

    if (!id) {
        showToast("Choose a user first.");
        return;
    }

    try {
        await apiFetch(`/auth/users/${id}/assign-admin`, {
            method: "PATCH"
        });

        showToast("Admin assigned successfully.");
        await loadUsers();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function deleteAdmin(id) {
    const confirmed = confirm("Are you sure you want to delete this admin?");

    if (!confirmed) {
        return;
    }

    try {
        await apiFetch(`/auth/admin/${id}`, {
            method: "DELETE"
        }, true, "text");

        showToast("Admin deleted successfully.");
        await loadUsers();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function deleteSystemUser(id) {
    const confirmed = confirm("Are you sure you want to delete this user account?");

    if (!confirmed) {
        return;
    }

    try {
        await apiFetch(`/auth/users/${id}`, {
            method: "DELETE"
        }, true, "text");

        showToast("User deleted successfully.");
        await loadUsers();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function loadPayroll() {
    const tbody = document.getElementById("payrollTableBody");

    if (!tbody) {
        return;
    }

    tbody.innerHTML = "";

    state.employees.forEach((employee) => {
        const note = state.payrollNotes[employee.id] || "No payroll reason added yet.";

        tbody.innerHTML += `
            <tr>
                <td>${escapeHtml(employee.firstName || "")} ${escapeHtml(employee.lastName || "")}</td>
                <td>${formatMoney(employee.salary)}</td>
                <td>${formatMoney(employee.pendingBonus)}</td>
                <td>${formatMoney(employee.pendingDeduction)}</td>
                <td>${formatMoney(employee.netSalary)}</td>
                <td>
                    <div class="action-row">
                        <button class="ghost-button" onclick="promptPayrollAdjustment(${employee.id}, 'base-salary', 'set')">Salary</button>
                        <button class="ghost-button" onclick="promptPayrollAdjustment(${employee.id}, 'bonus', 'add')">Add bonus</button>
                        <button class="ghost-button" onclick="promptPayrollAdjustment(${employee.id}, 'bonus', 'set')">Edit bonus</button>
                        <button class="ghost-button" onclick="promptPayrollAdjustment(${employee.id}, 'deduction', 'add')">Add deduction</button>
                        <button class="ghost-button" onclick="promptPayrollAdjustment(${employee.id}, 'deduction', 'set')">Edit deduction</button>
                        <button class="primary-button" onclick="generatePayroll(${employee.id})">Save</button>
                    </div>
                </td>
            </tr>

            <tr class="payroll-note-row">
                <td colspan="6">
                    <div class="payroll-reason-box">
                        <strong>Reason / Charge Note:</strong>
                        <span>${escapeHtml(note)}</span>
                    </div>
                </td>
            </tr>
        `;
    });
}

async function promptPayrollAdjustment(empId, field, mode) {
    const labels = {
        "base-salary": "salary",
        bonus: "bonus",
        deduction: "deduction"
    };

    const amountText = window.prompt(
        `Enter ${mode === "add" ? "additional" : "new"} ${labels[field]} amount`
    );

    if (amountText === null) {
        return;
    }

    const amount = Number(amountText);

    if (!Number.isFinite(amount) || amount < 0) {
        showToast("Enter a valid non-negative amount");
        return;
    }

    const reason = window.prompt(
        `Write the reason for this ${labels[field]} change`
    ) || "";

    const method = mode === "add" && field !== "base-salary" ? "PATCH" : "PUT";
    const endpointMethod = field === "base-salary" ? "PATCH" : method;

    try {
        await apiFetch(`/api/payroll/${empId}/${field}`, {
            method: endpointMethod,
            body: JSON.stringify({ amount, reason })
        });

        state.payrollNotes[empId] =
            `${labels[field].toUpperCase()} | Amount: ${formatMoney(amount)} | Reason: ${reason || "No reason provided"}`;

        localStorage.setItem("emsPayrollNotes", JSON.stringify(state.payrollNotes));

        showToast(`${labels[field]} saved`);

        await loadEmployees();
        loadPayroll();
        renderMetrics();
        renderChart();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function generatePayroll(empId) {
    try {
        await apiFetch(`/api/payroll/${empId}/generate`, {
            method: "POST",
            body: JSON.stringify({ monthYear: getCurrentMonthYear() })
        });

        showToast("Payroll saved successfully");
        await loadEmployees();
        loadPayroll();
        renderMetrics();
        renderChart();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

function getCurrentMonthYear() {
    const date = new Date();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const year = date.getFullYear();
    return `${month}-${year}`;
}

async function loadAttendance() {
    const container = document.getElementById("attendanceList");

    if (!container) {
        return;
    }

    container.innerHTML = "";

    state.employees.forEach((employee) => {
        container.innerHTML += `
            <div class="list-row">
                <div>
                    <strong>${escapeHtml(employee.firstName || "")} ${escapeHtml(employee.lastName || "")}</strong>
                    <small>${escapeHtml(employee.email || "-")}</small>
                </div>

                <button class="primary-button" onclick="clockIn(${employee.id})">Clock in</button>
            </div>
        `;
    });
}

async function clockIn(empId) {
    try {
        await apiFetch(`/api/attendance/clock-in/${empId}`, {
            method: "POST"
        });

        showToast("Clock-in recorded");

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function loadLeaveApprovals() {
    const container = document.getElementById("leaveApprovalsList");

    if (!container) {
        return;
    }

    try {
        const requests = await apiFetch("/api/leave");

        container.innerHTML = requests.length ? "" : `<p class="muted">No requests.</p>`;

        requests.forEach((request) => {
            container.innerHTML += `
                <div class="list-row">
                    <div>
                        <strong>${escapeHtml(request.employee?.firstName || "Employee")} ${escapeHtml(request.employee?.lastName || "")}</strong>
                        <small>${request.startDate} to ${request.endDate} - ${escapeHtml(request.reason || "")} (${escapeHtml(request.status || "")})</small>
                    </div>

                    <div class="action-row">
                        <button class="primary-button" onclick="updateLeaveStatus(${request.id}, 'APPROVED')">Approve</button>
                        <button class="ghost-button" onclick="updateLeaveStatus(${request.id}, 'REJECTED')">Reject</button>
                    </div>
                </div>
            `;
        });

    } catch {
        container.innerHTML = `<p class="muted">No requests.</p>`;
    }
}

async function loadMyLeave() {
    const container = document.getElementById("myLeaveList");

    if (!container) {
        return;
    }

    try {
        const requests = await apiFetch("/api/leave/me");

        container.innerHTML = requests.length ? "" : `<p class="muted">No requests.</p>`;

        requests.forEach((request) => {
            container.innerHTML += `
                <div class="list-row">
                    <div>
                        <strong>${request.startDate} to ${request.endDate}</strong>
                        <small>${escapeHtml(request.reason || "")} (${escapeHtml(request.status || "")})</small>
                    </div>
                </div>
            `;
        });

    } catch {
        container.innerHTML = `<p class="muted">No requests.</p>`;
    }
}

async function handleLeaveRequest(e) {
    e.preventDefault();

    try {
        await apiFetch("/api/leave/request", {
            method: "POST",
            body: JSON.stringify({
                startDate: document.getElementById("leaveStart").value,
                endDate: document.getElementById("leaveEnd").value,
                reason: document.getElementById("leaveReason").value.trim()
            })
        });

        document.getElementById("leaveRequestForm").reset();
        showToast("Leave request submitted");
        await loadMyLeave();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function updateLeaveStatus(id, status) {
    try {
        await apiFetch(`/api/leave/${id}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status })
        });

        showToast(`Leave ${status.toLowerCase()}`);
        await loadLeaveApprovals();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function loadNotifications() {
    const list = document.getElementById("notificationsList");

    if (!list) {
        return;
    }

    try {
        const notifications = await apiFetch("/api/notifications");
        const unread = notifications.filter((n) => !n.read && !n.isRead);

        document.getElementById("notifBadge")?.classList.toggle("hidden", unread.length === 0);

        list.innerHTML = notifications.length ? "" : `<p class="muted">No notifications.</p>`;

        notifications.forEach((notification) => {
            const title = notification.title || "Notification";
            const message = notification.message || "";
            const targetPage = notification.targetPage || "";
            const targetId = notification.targetId || "";

            list.innerHTML += `
                <div class="notification-item"
                     onclick="handleNotificationClick(${notification.id}, '${escapeJs(targetPage)}', '${escapeJs(targetId)}')">
                    <strong>${escapeHtml(title)}</strong>
                    <small>${escapeHtml(message)}</small>
                </div>
            `;
        });

    } catch {
        list.innerHTML = `<p class="muted">Notifications unavailable.</p>`;
    }
}

async function loadChatUsers() {
    const list = document.getElementById("chatUsersList");

    try {
        state.chatUsers = await apiFetch("/api/messages/users");
        renderChatUsers();

    } catch (e) {
        if (list) {
            list.innerHTML = `<p class="danger-text">${escapeHtml(cleanErrorMessage(e.message))}</p>`;
        }
    }
}

function renderChatUsers(term = "") {
    const list = document.getElementById("chatUsersList");

    if (!list) {
        return;
    }

    const currentUsername = state.currentUser?.username;

    const filtered = state.chatUsers.filter((user) => {
        const username = user.username || "";
        const role = user.role || "";

        if (currentUsername && username === currentUsername) {
            return false;
        }

        return `${username} ${role}`.toLowerCase().includes(term.toLowerCase());
    });

    list.innerHTML = filtered.length ? "" : `<p class="muted p-1">No users found.</p>`;

    filtered.forEach((user) => {
        const id = user.id || user.userId;
        const username = user.username || "User";
        const role = user.role || "USER";
        const avatar = username.charAt(0).toUpperCase();

        list.innerHTML += `
            <div class="chat-user-item ${state.selectedChatUserId === id ? "active" : ""}"
                 onclick="openConversation(${id}, '${escapeJs(username)}', '${escapeJs(role)}')">
                <div class="chat-user-avatar">${escapeHtml(avatar)}</div>

                <div class="chat-user-meta">
                    <strong>${escapeHtml(username)}</strong>
                    <small>${escapeHtml(role)}</small>
                </div>
            </div>
        `;
    });

    refreshIcons();
}

async function openConversation(userId, username, role = "") {
    state.selectedChatUserId = userId;

    setText("activeChatName", username);
    setText("activeChatStatus", role || "User");
    setText("activeChatAvatar", username.charAt(0).toUpperCase());

    const chatSearchValue = document.getElementById("chatUserSearchInput")?.value.trim() || "";
    renderChatUsers(chatSearchValue);

    const list = document.getElementById("chatMessagesList");

    list.innerHTML = `
        <div class="empty-chat-state">
            <h3>Loading conversation...</h3>
        </div>
    `;

    try {
        const messages = await apiFetch(`/api/messages/conversation/${userId}`);
        renderConversation(messages);
        await loadNotifications();

    } catch (e) {
        list.innerHTML = `<p class="danger-text">${escapeHtml(cleanErrorMessage(e.message))}</p>`;
    }

    refreshIcons();
}

function renderConversation(messages) {
    const list = document.getElementById("chatMessagesList");

    if (!list) {
        return;
    }

    list.innerHTML = messages.length
        ? ""
        : `
            <div class="empty-chat-state">
                <i data-lucide="send"></i>
                <h3>No messages yet</h3>
                <p>Send the first message.</p>
            </div>
        `;

    const myUsername = state.currentUser?.username;

    messages.forEach((message) => {
        const mine = message.senderUsername === myUsername;

        let messageContent = escapeHtml(message.content || "");

        if (message.messageType === "VOICE") {
            messageContent = `<audio controls src="${message.attachmentUrl}"></audio>`;
        }

        if (message.messageType === "IMAGE") {
            messageContent = `
                <img src="${message.attachmentUrl}" class="chat-image-preview" alt="image">
                <a href="${message.attachmentUrl}" target="_blank">${escapeHtml(message.attachmentFileName || "Open image")}</a>
            `;
        }

        if (message.messageType === "FILE") {
            messageContent = `
                <a href="${message.attachmentUrl}" target="_blank">
                    📎 ${escapeHtml(message.attachmentFileName || "Download file")}
                </a>
            `;
        }

        list.innerHTML += `
            <div class="message-row ${mine ? "sent" : "received"}">
                <div class="message-bubble">
                    ${messageContent}
                    <span class="message-time">${formatDate(message.sentAt)}</span>
                </div>
            </div>
        `;
    });

    list.scrollTop = list.scrollHeight;
    refreshIcons();
}

async function handleSendChatMessage(e) {
    e.preventDefault();

    if (!state.selectedChatUserId) {
        showToast("Select a user first.");
        return;
    }

    const input = document.getElementById("chatMessageInput");
    const content = input.value.trim();

    if (!content) {
        return;
    }

    try {
        await apiFetch("/api/messages/send", {
            method: "POST",
            body: JSON.stringify({
                receiverId: state.selectedChatUserId,
                content
            })
        });

        input.value = "";

        await openConversation(
            state.selectedChatUserId,
            document.getElementById("activeChatName").textContent,
            document.getElementById("activeChatStatus").textContent
        );

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function handleFileMessage(e) {
    const file = e.target.files[0];

    if (!file) {
        return;
    }

    if (!state.selectedChatUserId) {
        showToast("Select a user first.");
        e.target.value = "";
        return;
    }

    const type = file.type.startsWith("image/") ? "IMAGE" : "FILE";

    await uploadChatFile(file, type);

    e.target.value = "";
}

async function handleVoiceMessage() {
    if (!state.selectedChatUserId) {
        showToast("Select a user first.");
        return;
    }

    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        showToast("Voice recording is not supported in this browser.");
        return;
    }

    if (state.isRecording) {
        state.mediaRecorder.stop();
        state.isRecording = false;
        showToast("Voice recording stopped.");
        return;
    }

    try {
        const stream = await navigator.mediaDevices.getUserMedia({ audio: true });

        state.recordedChunks = [];
        state.mediaRecorder = new MediaRecorder(stream);

        state.mediaRecorder.ondataavailable = (event) => {
            if (event.data.size > 0) {
                state.recordedChunks.push(event.data);
            }
        };

        state.mediaRecorder.onstop = async () => {
            const audioBlob = new Blob(state.recordedChunks, {
                type: "audio/webm"
            });

            const voiceFile = new File(
                [audioBlob],
                `voice-${Date.now()}.webm`,
                { type: "audio/webm" }
            );

            await uploadChatFile(voiceFile, "VOICE");

            stream.getTracks().forEach((track) => track.stop());
        };

        state.mediaRecorder.start();
        state.isRecording = true;

        showToast("Recording... click mic again to stop.");

    } catch {
        showToast("Microphone permission denied.");
    }
}

async function uploadChatFile(file, messageType) {
    const formData = new FormData();

    formData.append("receiverId", state.selectedChatUserId);
    formData.append("messageType", messageType);
    formData.append("file", file);

    try {
        const response = await fetch("/api/messages/upload", {
            method: "POST",
            headers: {
                Authorization: `Bearer ${state.token}`
            },
            body: formData
        });

        if (!response.ok) {
            throw new Error(await response.text());
        }

        await openConversation(
            state.selectedChatUserId,
            document.getElementById("activeChatName").textContent,
            document.getElementById("activeChatStatus").textContent
        );

        showToast("Message sent.");

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function handleNotificationClick(notificationId, targetPage, targetId) {
    try {
        await apiFetch(`/api/notifications/${notificationId}/read`, {
            method: "PATCH"
        });
    } catch {
        // ignore
    }

    if (targetPage === "messages" && targetId) {
        openSection("messages");
        await loadChatUsers();

        const targetUser = state.chatUsers.find((user) =>
            String(user.id || user.userId) === String(targetId)
        );

        if (targetUser) {
            await openConversation(
                targetUser.id || targetUser.userId,
                targetUser.username,
                targetUser.role
            );
        }
    }

    document.getElementById("notificationsPanel")?.classList.remove("open");
    await loadNotifications();
}

async function handleAskAiGuide(e) {
    e.preventDefault();

    const input = document.getElementById("aiGuideInput");
    const question = input.value.trim();

    if (!question) {
        return;
    }

    input.value = "";
    await askAiGuide(question);
}

async function askQuickGuide(question) {
    await askAiGuide(question);
}

async function askAiGuide(question) {
    const box = document.getElementById("aiGuideMessages");

    if (!box) {
        return;
    }

    box.innerHTML += `<div class="ai-message user">${escapeHtml(question)}</div>`;

    try {
        const response = await apiFetch("/api/ai-guide/ask", {
            method: "POST",
            body: JSON.stringify({
                question,
                currentPage: document.querySelector("[data-section].active")?.dataset.section || ""
            })
        });

        box.innerHTML += `<div class="ai-message bot">${escapeHtml(response.answer || "I could not answer that.")}</div>`;

    } catch {
        box.innerHTML += `<div class="ai-message bot">AI Guide backend is not ready yet.</div>`;
    }

    box.scrollTop = box.scrollHeight;
}

function handleSearch(e) {
    const term = e.target.value.trim().toLowerCase();
    const activeSection = document.querySelector("[data-section].active")?.dataset.section || "overview";

    if (activeSection === "people") {
        state.visibleEmployees = term
            ? state.employees.filter((emp) =>
                `${emp.firstName || ""} ${emp.lastName || ""} ${emp.email || ""} ${emp.currentProject || ""} ${emp.department?.name || ""}`
                    .toLowerCase()
                    .includes(term)
            )
            : state.employees;

        renderEmployees();
        return;
    }

    if (activeSection === "departments") {
        renderDepartments(term);
        return;
    }

    if (activeSection === "users") {
        renderUsers(term);
        return;
    }

    if (activeSection === "messages") {
        renderChatUsers(term);
        return;
    }

    document.querySelectorAll("[data-view]:not(.hidden) table tbody tr, [data-view]:not(.hidden) .list-row").forEach((row) => {
        row.style.display = row.textContent.toLowerCase().includes(term) ? "" : "none";
    });
}

async function updateUserStatus(id, status) {
    try {
        await apiFetch(`/auth/${id}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status })
        });

        showToast(status === "REJECTED" ? "User rejected and deleted." : `User marked as ${status}`);
        await loadPendingApprovals();
        await loadUsers();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function deleteEmployee(id) {
    const confirmed = confirm("Are you sure you want to delete this employee?");

    if (!confirmed) {
        return;
    }

    try {
        await apiFetch(`/employees/${id}`, {
            method: "DELETE"
        }, true, "text");

        showToast("Employee deleted");
        await loadEmployees();
        renderMetrics();
        renderChart();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

async function handleProfileUpdate(e) {
    e.preventDefault();

    try {
        await apiFetch("/employees/me", {
            method: "PUT",
            body: JSON.stringify({
                firstName: document.getElementById("profileFirstName").value.trim(),
                lastName: document.getElementById("profileLastName").value.trim(),
                email: document.getElementById("profileEmail").value.trim(),
                age: Number(document.getElementById("profileAge").value || 0),
                phoneNumber: document.getElementById("profilePhone").value.trim(),
                profileDetails: document.getElementById("profileDetails").value.trim()
            })
        });

        showToast("Profile updated");
        await loadMyProfile();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

function openEmployeeModal() {
    populateDepartmentSelect();
    document.getElementById("employeeModal")?.showModal();
}

async function handleEmployeeCreate(e) {
    e.preventDefault();

    try {
        const firstName = document.getElementById("employeeFirstName").value.trim();
        const lastName = document.getElementById("employeeLastName").value.trim();

        await apiFetch("/employees", {
            method: "POST",
            body: JSON.stringify({
                firstName,
                lastName,
                email: document.getElementById("employeeEmail").value.trim(),
                age: Number(document.getElementById("employeeAge").value || 0),
                phoneNumber: document.getElementById("employeePhone").value.trim(),
                salary: Number(document.getElementById("employeeSalary").value || 0),
                currentProject: document.getElementById("employeeProject").value.trim(),
                department: document.getElementById("employeeDepartment").value
                    ? { id: Number(document.getElementById("employeeDepartment").value) }
                    : null,
                password: buildAutoPassword(firstName, lastName)
            })
        });

        document.getElementById("employeeForm").reset();
        document.getElementById("employeeModal")?.close();

        showToast(`Employee added. Auto password: ${buildAutoPassword(firstName, lastName)}`);
        await loadEmployees();
        renderMetrics();
        renderChart();

    } catch (e) {
        showToast(cleanErrorMessage(e.message));
    }
}

function buildAutoPassword(firstName, lastName) {
    return `${firstName || ""}${lastName || ""}`.replace(/\s+/g, "").toUpperCase() + "123";
}

function renderMetrics() {
    const employees = state.employees || [];
    const departments = state.departments || [];

    const totalSalary = employees.reduce((sum, employee) => {
        return sum + Number(employee.netSalary ?? employee.salary ?? 0);
    }, 0);

    const average = employees.length ? totalSalary / employees.length : 0;

    setText("employeeCount", employees.length);
    setText("departmentCount", departments.length);
    setText("payrollTotal", formatMoney(totalSalary));
    setText("averageSalary", formatMoney(average));
}

function renderChart() {
    const canvas = document.getElementById("salaryChart");

    if (!canvas || !window.Chart) {
        return;
    }

    const labels = (state.employees || []).map((e) => {
        return `${e.firstName || ""} ${e.lastName || ""}`.trim() || e.email || "Employee";
    });

    const values = (state.employees || []).map((e) => {
        return Number(e.netSalary ?? e.salary ?? 0);
    });

    if (state.chartInstance) {
        state.chartInstance.destroy();
    }

    state.chartInstance = new Chart(canvas, {
        type: "bar",
        data: {
            labels,
            datasets: [{
                label: "Salary",
                data: values
            }]
        },
        options: {
            responsive: true,
            plugins: {
                legend: {
                    display: false
                }
            }
        }
    });
}

function showDashboard() {
    document.getElementById("appShell")?.classList.remove("hidden");
    document.getElementById("authPanel")?.classList.add("hidden");
}

function showAuth() {
    document.getElementById("appShell")?.classList.add("hidden");
    document.getElementById("authPanel")?.classList.remove("hidden");
}

function logout() {
    localStorage.removeItem("emsToken");
    state.token = "";
    location.reload();
}

async function apiFetch(endpoint, options = {}, includeAuth = true, responseType = "json") {
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };

    if (includeAuth && state.token) {
        headers.Authorization = `Bearer ${state.token}`;
    }

    const response = await fetch(endpoint, {
        ...options,
        headers
    });

    const text = await response.text();

    if (!response.ok) {
        const error = new Error(text || response.statusText || "Request failed");
        error.status = response.status;
        throw error;
    }

    if (responseType === "text") {
        return text;
    }

    if (!text) {
        return null;
    }

    try {
        return JSON.parse(text);
    } catch {
        return text;
    }
}

function showToast(message) {
    const toast = document.getElementById("toast");

    if (!toast) {
        return;
    }

    toast.textContent = message;
    toast.classList.add("visible");

    setTimeout(() => {
        toast.classList.remove("visible");
    }, 3000);
}

function cleanErrorMessage(message) {
    if (!message) {
        return "Something went wrong.";
    }

    return message
        .replace(/^"|"$/g, "")
        .replace("Access Denied", "No requests");
}

function refreshIcons() {
    if (window.lucide) {
        window.lucide.createIcons();
    }
}

function formatMoney(value) {
    const number = Number(value || 0);

    return number.toLocaleString("en-US", {
        style: "currency",
        currency: "USD"
    });
}

function formatDate(value) {
    if (!value) {
        return "-";
    }

    try {
        return new Date(value).toLocaleDateString();
    } catch {
        return String(value);
    }
}

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

function escapeJs(value) {
    return String(value ?? "")
        .replaceAll("\\", "\\\\")
        .replaceAll("'", "\\'")
        .replaceAll("\n", "\\n")
        .replaceAll("\r", "");
}

function setText(id, value) {
    const el = document.getElementById(id);

    if (el) {
        el.textContent = value;
    }
}

function setValue(id, value) {
    const el = document.getElementById(id);

    if (el) {
        el.value = value;
    }
}