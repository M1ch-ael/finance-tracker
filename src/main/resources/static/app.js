'use strict';

const $ = id => document.getElementById(id);
const PAGE_SIZE = 10;
const STATUS_LABELS = {PLANNED: 'Запланирована', COMPLETED: 'Проведена', CANCELLED: 'Отменена'};

let me = null;
let categories = [];
let page = 1;
let editingId = null;

/* ---------- вспомогательное ---------- */

async function api(method, url, body) {
    const options = {method, headers: {}};
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }
    const response = await fetch(url, options);
    if (response.status === 204) {
        return null;
    }
    let data = null;
    try {
        data = await response.json();
    } catch {
        data = null;
    }
    if (!response.ok) {
        const error = new Error(data && data.error ? data.error : 'Ошибка ' + response.status);
        error.status = response.status;
        throw error;
    }
    return data;
}

function el(tag, props = {}, ...children) {
    const node = document.createElement(tag);
    Object.assign(node, props);
    for (const child of children) {
        node.append(child);
    }
    return node;
}

const money = value => Number(value).toFixed(2);

function today() {
    const d = new Date();
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0')
        + '-' + String(d.getDate()).padStart(2, '0');
}

function setVisible(node, visible) {
    node.classList.toggle('hidden', !visible);
}

function showError(id, message) {
    const node = $(id);
    node.textContent = message || '';
    setVisible(node, Boolean(message));
}

/** Выполняет действие, ошибки показывает в верхнем блоке; при 401 возвращает на вход. */
async function guarded(action) {
    showError('app-error', '');
    try {
        await action();
    } catch (error) {
        if (error.status === 401) {
            showAuth();
        } else {
            showError('app-error', error.message);
        }
    }
}

function categoryOf(id) {
    return categories.find(c => c.id === id);
}

/* ---------- вход ---------- */

function showAuth() {
    me = null;
    setVisible($('app-view'), false);
    setVisible($('auth-view'), true);
}

async function showApp() {
    setVisible($('auth-view'), false);
    setVisible($('app-view'), true);
    $('user-info').textContent = me.username + ' (' + me.role + ')';
    setVisible($('admin-card'), me.role === 'ADMIN');
    $('t-date').value = today();
    await guarded(refreshAll);
}

async function doAuth(register) {
    showError('auth-error', '');
    const username = $('auth-username').value;
    const password = $('auth-password').value;
    try {
        if (register) {
            await api('POST', '/api/auth/register', {username, password});
        }
        me = await api('POST', '/api/auth/login', {username, password});
        $('auth-password').value = '';
        await showApp();
    } catch (error) {
        showError('auth-error', error.message);
    }
}

/* ---------- загрузка данных ---------- */

async function refreshAll() {
    await loadCategories();
    const tasks = [loadBalance(), loadTransactions()];
    if (me.role === 'ADMIN') {
        tasks.push(loadUsers());
    }
    await Promise.all(tasks);
}

async function loadUsers() {
    const users = await api('GET', '/api/admin/users');
    $('users-body').replaceChildren(...users.map(u => el('tr', {},
        el('td', {textContent: String(u.id)}),
        el('td', {textContent: u.username}),
        el('td', {textContent: u.role}),
        el('td', {className: 'num', textContent: String(u.transactionCount)}),
        el('td', {className: 'actions'},
            u.id === me.id ? '' : button('Удалить', () => deleteUser(u), 'danger')))));
}

async function deleteUser(user) {
    if (!confirm('Удалить пользователя «' + user.username + '» вместе со всеми его данными? Это необратимо.')) {
        return;
    }
    await guarded(async () => {
        await api('DELETE', '/api/admin/users/' + user.id);
        await loadUsers();
    });
}

async function loadCategories() {
    categories = await api('GET', '/api/categories');
    const label = c => c.name + ' (' + (c.type === 'INCOME' ? 'доход' : 'расход') + ')';

    const formSelect = $('t-category');
    const previous = formSelect.value;
    formSelect.replaceChildren(...categories.map(c => new Option(label(c), c.id)));
    if (previous && categoryOf(Number(previous))) {
        formSelect.value = previous;
    }

    const filterSelect = $('f-category');
    const previousFilter = filterSelect.value;
    filterSelect.replaceChildren(new Option('Все', ''), ...categories.map(c => new Option(label(c), c.id)));
    filterSelect.value = previousFilter;

    $('c-list').replaceChildren(...categories.map(c =>
        el('li', {}, label(c), el('button', {
            textContent: '×', title: 'Удалить',
            onclick: () => deleteCategory(c)
        }))));

    const budgetSelect = $('b-category');
    const previousBudget = budgetSelect.value;
    budgetSelect.replaceChildren(...categories
        .filter(c => c.type === 'EXPENSE')
        .map(c => new Option(c.name, c.id)));
    if (previousBudget) {
        budgetSelect.value = previousBudget;
    }
}

async function loadBalance() {
    const month = $('month').value;
    if (!month) {
        return;
    }
    const query = '?month=' + encodeURIComponent(month);
    const [summary, totals, budgets] = await Promise.all([
        api('GET', '/api/analytics/summary' + query),
        api('GET', '/api/analytics/categories' + query + '&type=EXPENSE'),
        api('GET', '/api/budgets' + query)
    ]);
    $('stat-income').textContent = money(summary.income);
    $('stat-expense').textContent = money(summary.expense);
    const balance = $('stat-balance');
    balance.textContent = money(summary.balance);
    balance.className = Number(summary.balance) >= 0 ? 'income' : 'expense';

    if (totals.length === 0) {
        $('cat-totals').replaceChildren(
            el('tr', {}, el('td', {colSpan: 4, className: 'muted', textContent: 'Нет расходов за месяц'})));
    } else {
        $('cat-totals').replaceChildren(...totals.map(t => el('tr', {},
            el('td', {textContent: t.categoryName}),
            el('td', {className: 'num', textContent: money(t.total)}),
            el('td', {className: 'num', textContent: String(t.count)}),
            el('td', {className: 'num', textContent: money(t.average)}))));
    }
    renderBudgets(budgets, totals);
}

function renderBudgets(budgets, totals) {
    if (budgets.length === 0) {
        $('budget-body').replaceChildren(el('tr', {},
            el('td', {colSpan: 5, className: 'muted', textContent: 'Лимиты на этот месяц не заданы'})));
        return;
    }
    const spentByCategory = new Map(totals.map(t => [t.categoryId, Number(t.total)]));
    $('budget-body').replaceChildren(...budgets.map(b => {
        const category = categoryOf(b.categoryId);
        const limit = Number(b.limitAmount);
        const spent = spentByCategory.get(b.categoryId) || 0;
        const left = limit - spent;
        const percent = limit > 0 ? Math.min(100, Math.round(spent / limit * 100)) : 0;

        const fill = el('span');
        fill.style.width = percent + '%';
        const bar = el('div', {
            className: 'bar' + (spent > limit ? ' over' : percent >= 80 ? ' warn' : ''),
            title: percent + '%'
        }, fill);

        return el('tr', {},
            el('td', {textContent: category ? category.name : '#' + b.categoryId}),
            el('td', {className: 'num', textContent: money(limit)}),
            el('td', {className: 'num', textContent: money(spent)}),
            el('td', {className: 'num ' + (left < 0 ? 'expense' : ''), textContent: money(left)}),
            el('td', {}, bar));
    }));
}

async function saveBudget() {
    await guarded(async () => {
        const month = $('month').value;
        if (!month) {
            throw new Error('Выберите месяц в блоке «Баланс за месяц»');
        }
        if (!$('b-category').value) {
            throw new Error('Нет категорий расходов');
        }
        const limitText = $('b-limit').value;
        await api('PUT', '/api/budgets', {
            categoryId: Number($('b-category').value),
            month,
            limit: limitText === '' ? null : Number(limitText)
        });
        $('b-limit').value = '';
        await loadBalance();
    });
}

function filterParams() {
    const params = new URLSearchParams();
    const filters = [['from', 'f-from'], ['to', 'f-to'], ['categoryId', 'f-category'],
        ['type', 'f-type'], ['status', 'f-status'], ['q', 'f-q'], ['sort', 'f-sort']];
    for (const [key, id] of filters) {
        const value = $(id).value.trim();
        if (value) {
            params.set(key, value);
        }
    }
    return params;
}

async function loadTransactions() {
    const params = filterParams();
    params.set('page', page);
    params.set('size', PAGE_SIZE);
    const result = await api('GET', '/api/transactions?' + params);

    if (result.items.length === 0) {
        $('tx-body').replaceChildren(
            el('tr', {}, el('td', {colSpan: 6, className: 'muted', textContent: 'Ничего не найдено'})));
    } else {
        $('tx-body').replaceChildren(...result.items.map(transactionRow));
    }
    $('p-label').textContent = 'Страница ' + result.page;
    $('p-prev').disabled = result.page <= 1;
    $('p-next').disabled = !result.hasNext;
}

async function exportCsv() {
    await guarded(async () => {
        const response = await fetch('/api/export/transactions.csv?' + filterParams());
        if (!response.ok) {
            let message = 'Ошибка ' + response.status;
            try {
                message = (await response.json()).error;
            } catch {
                // тело ответа не JSON: оставляем общее сообщение
            }
            throw Object.assign(new Error(message), {status: response.status});
        }
        const url = URL.createObjectURL(await response.blob());
        const link = el('a', {href: url, download: 'transactions.csv'});
        document.body.append(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
    });
}

$('f-export').onclick = exportCsv;

function transactionRow(t) {
    const category = categoryOf(t.categoryId);
    const isIncome = category && category.type === 'INCOME';
    const amount = el('td', {
        className: 'num ' + (isIncome ? 'income' : 'expense'),
        textContent: (isIncome ? '+' : '−') + money(t.amount)
    });

    const actions = el('td', {className: 'actions'});
    if (t.status === 'PLANNED') {
        actions.append(button('Провести', () => changeStatus(t, 'COMPLETED')));
    }
    if (t.status !== 'CANCELLED') {
        actions.append(button('Изменить', () => startEdit(t)));
        actions.append(button('Отменить', () => changeStatus(t, 'CANCELLED')));
    }
    actions.append(button('Удалить', () => deleteTransaction(t), 'danger'));

    return el('tr', {},
        el('td', {textContent: t.date}),
        el('td', {textContent: category ? category.name : '#' + t.categoryId}),
        el('td', {textContent: t.description}),
        amount,
        el('td', {}, el('span', {className: 'badge ' + t.status, textContent: STATUS_LABELS[t.status]})),
        actions);
}

function button(text, handler, kind = 'secondary') {
    return el('button', {textContent: text, className: kind, onclick: handler});
}

/* ---------- действия ---------- */

async function submitTransaction() {
    await guarded(async () => {
        if (!$('t-category').value) {
            throw new Error('Сначала создайте категорию');
        }
        const amountText = $('t-amount').value;
        const body = {
            categoryId: Number($('t-category').value),
            amount: amountText === '' ? null : Number(amountText),
            description: $('t-description').value,
            date: $('t-date').value || null
        };
        if (editingId === null) {
            await api('POST', '/api/transactions', body);
        } else {
            await api('PUT', '/api/transactions/' + editingId, body);
        }
        resetForm();
        await Promise.all([loadBalance(), loadTransactions()]);
    });
}

function startEdit(t) {
    editingId = t.id;
    $('t-category').value = String(t.categoryId);
    $('t-amount').value = t.amount;
    $('t-date').value = t.date;
    $('t-description').value = t.description;
    $('t-submit').textContent = 'Сохранить';
    $('form-title').textContent = 'Редактирование транзакции';
    setVisible($('t-cancel'), true);
    $('form-title').scrollIntoView({behavior: 'smooth'});
}

function resetForm() {
    editingId = null;
    $('t-amount').value = '';
    $('t-description').value = '';
    $('t-date').value = today();
    $('t-submit').textContent = 'Добавить';
    $('form-title').textContent = 'Новая транзакция';
    setVisible($('t-cancel'), false);
}

async function changeStatus(t, status) {
    await guarded(async () => {
        await api('POST', '/api/transactions/' + t.id + '/status', {status});
        await Promise.all([loadBalance(), loadTransactions()]);
    });
}

async function deleteTransaction(t) {
    if (!confirm('Удалить транзакцию «' + t.description + '»?')) {
        return;
    }
    await guarded(async () => {
        await api('DELETE', '/api/transactions/' + t.id);
        if (editingId === t.id) {
            resetForm();
        }
        await Promise.all([loadBalance(), loadTransactions()]);
    });
}

async function addCategory() {
    await guarded(async () => {
        await api('POST', '/api/categories', {name: $('c-name').value, type: $('c-type').value});
        $('c-name').value = '';
        await loadCategories();
    });
}

async function deleteCategory(category) {
    if (!confirm('Удалить категорию «' + category.name + '»?')) {
        return;
    }
    await guarded(async () => {
        await api('DELETE', '/api/categories/' + category.id);
        await loadCategories();
    });
}

function applyFilters() {
    page = 1;
    guarded(loadTransactions);
}

function resetFilters() {
    for (const id of ['f-from', 'f-to', 'f-category', 'f-type', 'f-status', 'f-q']) {
        $(id).value = '';
    }
    $('f-sort').value = 'DATE_DESC';
    applyFilters();
}

/* ---------- подключение событий ---------- */

$('btn-login').onclick = () => doAuth(false);
$('btn-register').onclick = () => doAuth(true);
$('auth-password').addEventListener('keydown', e => {
    if (e.key === 'Enter') {
        doAuth(false);
    }
});
$('btn-logout').onclick = async () => {
    await api('POST', '/api/auth/logout');
    showAuth();
};

$('month').onchange = () => guarded(loadBalance);
$('t-submit').onclick = submitTransaction;
$('t-cancel').onclick = resetForm;
$('c-add').onclick = addCategory;
$('f-reset').onclick = resetFilters;
$('b-save').onclick = saveBudget;
for (const id of ['f-from', 'f-to', 'f-category', 'f-type', 'f-status', 'f-q', 'f-sort']) {
    $(id).addEventListener('change', applyFilters);
}
$('p-prev').onclick = () => {
    page -= 1;
    guarded(loadTransactions);
};
$('p-next').onclick = () => {
    page += 1;
    guarded(loadTransactions);
};

(async function init() {
    $('month').value = today().slice(0, 7);
    try {
        me = await api('GET', '/api/auth/me');
        await showApp();
    } catch {
        showAuth();
    }
})();