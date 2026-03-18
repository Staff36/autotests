let cases = null;
let casesOnExecution = [];
let executeButton = null;
let stompClient = null;
let isModalOpened = false;

// Для пагинации и поиска
let currentPage = 1;
let pageSize = 10;
let searchQuery = '';

// Множество выбранных кейсов
const selectedCases = new Set();

// Флаг фильтра "только выбранные"
let showOnlySelected = false;

// Таймер для debounce поиска
let searchTimeout;

// Хранилище времени старта для каждого кейса
const caseStartTimes = {};

// Хранилище финальных результатов (для восстановления при перерисовке)
const caseResults = {};

// Хранилище последнего шага выполнения (для отображения ошибки)
const lastProgressStep = {};

const API_BASE = 'http://localhost:9999';
const WS_URL = 'ws://localhost:9999/websocket';

// ===== Инициализация =====
window.addEventListener('DOMContentLoaded', () => {
    getCases();
});

// ===== Работа с API =====
async function fetchJson(url, options = {}) {
    const response = await fetch(url, options);
    if (!response.ok) {
        let errorText = '';
        try {
            errorText = await response.text();
        } catch {
            errorText = response.statusText;
        }
        throw new Error(`Ошибка ${response.status}: ${errorText}`);
    }
    return response.json();
}

// ===== Загрузка кейсов =====
async function getCases() {
    try {
        const data = await fetchJson(`${API_BASE}/cases`);
        cases = data;
        renderCasesTableWithPagination();
    } catch (error) {
        showStatus('Не удалось загрузить кейсы', 'error');
        console.error(error);
    }
}

// ===== Фильтрация по поиску и флагу "только выбранные" =====
function filterCases() {
    if (!cases) return [];
    let filtered = cases;

    if (searchQuery.trim()) {
        const query = searchQuery.toLowerCase();
        filtered = filtered.filter(c => c.name.toLowerCase().includes(query));
    }

    if (showOnlySelected) {
        filtered = filtered.filter(c => selectedCases.has(c.name));
    }

    return filtered;
}

// ===== Получение кейсов с результатом для экспорта =====
function getCasesWithResult() {
    if (!cases) return [];
    return cases.filter(c => caseResults[c.name] && caseResults[c.name].text !== '-');
}

// ===== Обновление состояния кнопки экспорта =====
function updateExportButtonState() {
    const exportBtn = document.getElementById('export-btn');
    if (!exportBtn) return;
    const hasResults = getCasesWithResult().length > 0;
    exportBtn.disabled = !hasResults;
}

// ===== Экспорт в CSV =====
window.exportToCSV = function() {
    const casesToExport = getCasesWithResult();
    if (casesToExport.length === 0) {
        alert('Нет кейсов с результатами для экспорта');
        return;
    }

    const headers = ['Name', 'Lang', 'Store', 'Customer', 'View', 'Delivery', 'Payment', 'Products', 'Services', 'Result', 'Progress'];

    const rows = casesToExport.map(c => {
        const result = caseResults[c.name] ? caseResults[c.name].text : '-';
        const progress = lastProgressStep[c.name] ? lastProgressStep[c.name].step : '-';

        return [
            c.name,
            c.lang,
            c.multistore || '-',
            c.customerId,
            c.view || '-',
            c.deliveryMode,
            c.paymentMode,
            getProductsLabel(c),
            getAddedServicesLabel(c),
            result,
            progress
        ];
    });

    const csvContent = [
        headers.join(','),
        ...rows.map(row => row.map(cell => `"${cell.replace(/"/g, '""')}"`).join(','))
    ].join('\n');

    const blob = new Blob(['\uFEFF' + csvContent], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    const url = URL.createObjectURL(blob);
    link.href = url;
    link.setAttribute('download', `cases_export_${new Date().toISOString().slice(0,10)}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
};

// ===== Отрисовка таблицы с пагинацией =====
function renderCasesTableWithPagination() {
    const filtered = filterCases();
    const total = filtered.length;
    const startIdx = (currentPage - 1) * pageSize;
    const endIdx = Math.min(startIdx + pageSize, total);
    const pageData = filtered.slice(startIdx, endIdx);

    renderCasesTable(pageData, total);
}

// ===== Вспомогательная функция для создания ячейки с классом =====
function createCell(text, className) {
    const td = document.createElement('td');
    td.textContent = text;
    if (className) td.classList.add(className);
    return td;
}

// Вспомогательная функция для создания ячейки с классом и опциональной подсказкой
function createCell(text, className, fullText) {
    const td = document.createElement('td');
    td.textContent = text;
    if (className) td.classList.add(className);
    // Если передан полный текст и он отличается, или просто есть текст, устанавливаем title
    if (fullText !== undefined) {
        td.title = fullText;
    } else if (text && text !== '-') {
        td.title = text; // полезно для обрезаемых полей
    }
    return td;
}

// ===== Отрисовка таблицы =====
function renderCasesTable(casesData, totalCount) {
    const wrapper = document.getElementById('case-wrapper');

    // Если контейнер пуст, создаём всю структуру
    if (wrapper.children.length === 0) {
        // Панель управления
        const controls = document.createElement('div');
        controls.className = 'cases__controls';
        controls.innerHTML = `
            <div class="controls-left">
                <div class="search-box">
                    <i class="fas fa-search"></i>
                    <input type="text" id="search-input" placeholder="Поиск по имени..." value="${escapeHtml(searchQuery)}">
                </div>
                <button class="filter-btn ${showOnlySelected ? 'active' : ''}" id="filter-selected-btn" title="Показать только выбранные">
                    <i class="fas fa-filter"></i> Только выбранные
                </button>
                <button class="btn btn--primary" id="create-case-btn" onclick="openCreateCaseModal()">
                    <i class="fas fa-plus"></i> Новый кейс
                </button>
            </div>
            <div class="stats">
                <span>Всего: <span id="total-count">${totalCount}</span></span>
                <span>Выбрано: <span id="selected-count">${selectedCases.size}</span></span>
            </div>
        `;
        wrapper.appendChild(controls);

        // Контейнер таблицы
        const tableContainer = document.createElement('div');
        tableContainer.id = 'cases-table-container';
        wrapper.appendChild(tableContainer);

        // Контейнер футера
        const footerContainer = document.createElement('div');
        footerContainer.id = 'cases-footer-container';
        wrapper.appendChild(footerContainer);

        // Обработчики для панели управления (добавляются один раз)
        document.getElementById('search-input').addEventListener('input', (e) => {
            clearTimeout(searchTimeout);
            searchTimeout = setTimeout(() => {
                searchQuery = e.target.value;
                currentPage = 1;
                renderCasesTableWithPagination();
            }, 300);
        });

        document.getElementById('filter-selected-btn').addEventListener('click', () => {
            showOnlySelected = !showOnlySelected;
            document.getElementById('filter-selected-btn').classList.toggle('active', showOnlySelected);
            currentPage = 1;
            renderCasesTableWithPagination();
        });
    }

    // Обновляем счётчики
    document.querySelector('#total-count').textContent = totalCount;
    document.querySelector('#selected-count').textContent = selectedCases.size;

    // Обновляем таблицу
    const tableContainer = document.getElementById('cases-table-container');
    tableContainer.innerHTML = '';

    const table = document.createElement('table');
    table.className = 'cases__table';

    // Заголовок
    const thead = document.createElement('thead');
    thead.innerHTML = `
        <tr>
            <th><i class="fas fa-play"></i></th>
            <th style="display:none;">Start</th>
            <th>Name</th>
            <th>Lang</th>
            <th>Store</th>
            <th>Customer</th>
            <th>View</th>
            <th>Delivery</th>
            <th>Payment</th>
            <th>Products</th>
            <th>Services</th>
            <th>Result</th>
            <th>Progress</th>
            <th><i class="fas fa-edit"></i></th>
        </tr>
    `;
    table.appendChild(thead);

    const tbody = document.createElement('tbody');

    casesData.forEach(caseItem => {
        const tr = document.createElement('tr');
        const caseName = caseItem.name;
        const isExecuting = casesOnExecution.includes(caseName);

        // Чекбокс
        const tdCheck = document.createElement('td');
        const checkbox = document.createElement('input');
        checkbox.type = 'checkbox';
        checkbox.className = 'case-checkbox';
        checkbox.id = caseName;
        checkbox.name = caseName;
        checkbox.checked = selectedCases.has(caseName);
        checkbox.addEventListener('change', (e) => {
            if (e.target.checked) {
                selectedCases.add(caseName);
            } else {
                selectedCases.delete(caseName);
            }
            document.querySelector('#selected-count').textContent = selectedCases.size;
            if (showOnlySelected) {
                renderCasesTableWithPagination();
            }
        });
        tdCheck.appendChild(checkbox);
        tr.appendChild(tdCheck);

        // Start time (скрыт) — берём из глобального хранилища, если есть
        const tdTime = document.createElement('td');
        tdTime.id = caseName + '-time';
        tdTime.style.display = 'none';
        tdTime.textContent = caseStartTimes[caseName] || '-';
        tr.appendChild(tdTime);

        // Ячейки данных с классами
        tr.appendChild(createCell(caseName, 'col-name'));
        tr.appendChild(createCell(caseItem.lang, 'col-lang'));
        tr.appendChild(createCell(caseItem.multistore ?? '-', 'col-store', caseItem.multistore));
        tr.appendChild(createCell(caseItem.customerId, 'col-customer'));
        tr.appendChild(createCell(caseItem.view ?? '-', 'col-view'));
        tr.appendChild(createCell(caseItem.deliveryMode, 'col-delivery', caseItem.deliveryMode));
        tr.appendChild(createCell(caseItem.paymentMode, 'col-payment', caseItem.paymentMode));
        tr.appendChild(createCell(getProductsLabel(caseItem), 'col-products'));
        tr.appendChild(createCell(getAddedServicesLabel(caseItem), 'col-services'));

        // Result — восстанавливаем из хранилища, если есть
        const tdResult = document.createElement('td');
        tdResult.id = caseName + '-result';
        tdResult.classList.add('col-result');
        if (isExecuting) {
            // Если кейс выполняется, показываем спиннер
            tdResult.innerHTML = '<i class="fas fa-spinner fa-spin" style="color: var(--samsung-blue);"></i>';
        } else if (caseResults[caseName]) {
            // Если есть сохранённый результат, отображаем его с обработчиком клика для логов
            const resultSpan = document.createElement('span');
            resultSpan.textContent = caseResults[caseName].text;
            resultSpan.className = caseResults[caseName].className;
            resultSpan.style.cursor = 'pointer';
            resultSpan.addEventListener('click', () => getLogForCase(caseName));
            tdResult.appendChild(resultSpan);
        } else {
            // Иначе просто прочерк
            tdResult.textContent = '-';
        }
        tr.appendChild(tdResult);

        // Progress — восстанавливаем из хранилища, если есть
        const tdProgress = document.createElement('td');
        tdProgress.id = caseName + '-progress';
        tdProgress.classList.add('col-progress');
        if (isExecuting) {
            // Для выполняющегося кейса показываем последний известный шаг (если есть)
            const last = lastProgressStep[caseName];
            if (last) {
                if (last.link) {
                    const link = document.createElement('a');
                    link.href = last.link;
                    link.target = '_blank';
                    link.textContent = last.step;
                    link.className = 'cases__select-link';
                    tdProgress.appendChild(link);
                } else {
                    tdProgress.textContent = last.step;
                }
            } else {
                tdProgress.textContent = '-';
            }
        } else {
            // Для завершённого кейса используем сохранённый прогресс (если есть, например для failed)
            const last = lastProgressStep[caseName];
            if (last) {
                if (last.link) {
                    const link = document.createElement('a');
                    link.href = last.link;
                    link.target = '_blank';
                    link.textContent = last.step;
                    link.className = 'cases__select-link';
                    tdProgress.appendChild(link);
                } else {
                    tdProgress.textContent = last.step;
                }
            } else {
                tdProgress.textContent = '-';
            }
        }
        tr.appendChild(tdProgress);

        // Edit
        const tdEdit = document.createElement('td');
        const editIcon = document.createElement('i');
        editIcon.className = 'fas fa-edit edit-case';
        editIcon.title = 'Редактировать кейс';
        editIcon.addEventListener('click', (e) => {
            e.stopPropagation();
            openEditCaseModal(caseName);
        });
        tdEdit.appendChild(editIcon);
        tr.appendChild(tdEdit);

        tbody.appendChild(tr);
    });
    table.appendChild(tbody);
    tableContainer.appendChild(table);

    // Обновляем футер
    const footerContainer = document.getElementById('cases-footer-container');
    footerContainer.innerHTML = '';

    const footer = document.createElement('div');
    footer.className = 'cases__footer';

    const selectLinks = document.createElement('div');
    selectLinks.className = 'cases__select-links';
    selectLinks.innerHTML = `
        <span class="cases__select-link" onclick="selectAllOnPage(true)">На странице</span>
        <span class="cases__select-link" onclick="selectAllOnPage(false)">Снять на стр.</span>
        <span class="cases__select-link" onclick="selectAllFiltered(true)">Все (${totalCount})</span>
        <span class="cases__select-link" onclick="selectAllFiltered(false)">Снять все</span>
    `;

    const start = totalCount === 0 ? 0 : (currentPage - 1) * pageSize + 1;
    const end = Math.min(start + pageSize - 1, totalCount);

    const pagination = document.createElement('div');
    pagination.className = 'pagination';
    pagination.innerHTML = `
        <select id="page-size" class="pagination__size">
            <option value="10" ${pageSize === 10 ? 'selected' : ''}>10</option>
            <option value="25" ${pageSize === 25 ? 'selected' : ''}>25</option>
            <option value="50" ${pageSize === 50 ? 'selected' : ''}>50</option>
            <option value="100" ${pageSize === 100 ? 'selected' : ''}>100</option>
        </select>
        <span class="pagination__info" id="page-info">
            ${start}-${end} из ${totalCount}
        </span>
        <button class="pagination__btn" id="prev-page" ${currentPage === 1 ? 'disabled' : ''}>
            <i class="fas fa-chevron-left"></i>
        </button>
        <button class="pagination__btn" id="next-page" ${end >= totalCount ? 'disabled' : ''}>
            <i class="fas fa-chevron-right"></i>
        </button>
    `;

    const actions = document.createElement('div');
    actions.className = 'cases__actions';

    const resetBtn = createButton('🔄 Сброс', 'btn--outline', () => {
        clearAllState();
        getCases(); // перезагрузит данные и перерисует
    });
    executeButton = createButton('▶️ Запустить', 'btn--primary', executeSelectedCases);
    if (casesOnExecution.length > 0) executeButton.disabled = true;

    // Кнопка экспорта CSV с id для обновления состояния
    const exportBtn = createButton('📥 CSV', 'btn--export', exportToCSV);
    exportBtn.id = 'export-btn';
    const hasResults = getCasesWithResult().length > 0;
    exportBtn.disabled = !hasResults;

    actions.append(resetBtn, executeButton, exportBtn);

    footer.append(selectLinks, pagination, actions);
    footerContainer.appendChild(footer);

    // Обработчики для пагинации
    document.getElementById('page-size').addEventListener('change', (e) => {
        pageSize = parseInt(e.target.value, 10);
        currentPage = 1;
        renderCasesTableWithPagination();
    });

    document.getElementById('prev-page').addEventListener('click', () => {
        if (currentPage > 1) {
            currentPage--;
            renderCasesTableWithPagination();
        }
    });

    document.getElementById('next-page').addEventListener('click', () => {
        const filtered = filterCases();
        if (currentPage * pageSize < filtered.length) {
            currentPage++;
            renderCasesTableWithPagination();
        }
    });
}

// Вспомогательные функции для таблицы
function createButton(text, className, onClick) {
    const btn = document.createElement('button');
    btn.className = `btn ${className}`;
    btn.innerHTML = text;
    btn.addEventListener('click', onClick);
    return btn;
}

function getProductsLabel(caseConfig) {
    if (!caseConfig.productsToCart) return '';
    return caseConfig.productsToCart.map(p => `[${p.sku}:${p.qty}]`).join(' ');
}

function getAddedServicesLabel(caseConfig) {
    if (!caseConfig.addedServices) return '';
    return caseConfig.addedServices.map(s => `[${s.type}]`).join(' ');
}

// ===== Управление выделением =====
window.selectAllOnPage = function(value) {
    const checkboxes = document.querySelectorAll('.case-checkbox');
    checkboxes.forEach(cb => {
        cb.checked = value;
        const caseName = cb.id;
        if (value) selectedCases.add(caseName);
        else selectedCases.delete(caseName);
    });
    document.querySelector('#selected-count').textContent = selectedCases.size;
    if (showOnlySelected) renderCasesTableWithPagination();
};

window.selectAllFiltered = function(value) {
    const filtered = filterCases();
    filtered.forEach(c => {
        const cb = document.getElementById(c.name);
        if (cb) {
            cb.checked = value;
            if (value) selectedCases.add(c.name);
            else selectedCases.delete(c.name);
        }
    });
    document.querySelector('#selected-count').textContent = selectedCases.size;
    renderCasesTableWithPagination();
};

// ===== Запуск выбранных кейсов =====
window.executeSelectedCases = function() {
    if (selectedCases.size === 0) {
        showStatus('Нет выбранных кейсов', 'error');
        return;
    }

    const casesToExecute = Array.from(selectedCases);
    const currentDate = new Date().toISOString();

    casesToExecute.forEach(caseName => {
        // Сохраняем время старта в глобальном объекте
        caseStartTimes[caseName] = currentDate;

        const timeCell = document.getElementById(caseName + '-time');
        if (timeCell) timeCell.textContent = currentDate;

        const cb = document.getElementById(caseName);
        if (cb) {
            const row = cb.closest('tr');
            if (row) row.style.backgroundColor = '';
        }

        // Удаляем старый результат и ставим спиннер
        delete caseResults[caseName];
        const resultCell = document.getElementById(caseName + '-result');
        if (resultCell) {
            resultCell.innerHTML = '<i class="fas fa-spinner fa-spin" style="color: var(--samsung-blue);"></i>';
        }
    });

    connect(casesToExecute);
};

// ===== Логи для кейса с прокруткой =====
window.getLogForCase = async function(caseName) {
    const startTimeElem = document.getElementById(caseName + '-time');
    const startTime = startTimeElem ? startTimeElem.textContent : '';
    const url = `${API_BASE}/logs?case=${caseName}&start=${encodeURIComponent(startTime)}`;

    try {
        const data = await fetchJson(url);
        const logsWrapper = document.getElementById('logs-wrapper');
        logsWrapper.style.display = 'block';
        logsWrapper.innerHTML = `
            <h2 class="logs__title">
                <i class="fas fa-scroll"></i> ЛОГИ: ${caseName}
            </h2>
            <div class="logs__body" id="logs-body"></div>
            <button class="logs__close" onclick="closeLogs()">
                <i class="fas fa-times"></i> Закрыть логи
            </button>
        `;
        const logsBody = document.getElementById('logs-body');
        data.forEach(line => {
            const p = document.createElement('div');
            p.className = 'logs__line';
            p.textContent = line;
            logsBody.appendChild(p);
        });

        // Плавная прокрутка к блоку логов
        logsWrapper.scrollIntoView({ behavior: 'smooth', block: 'start' });
    } catch (error) {
        showStatus('Ошибка загрузки логов', 'error');
    }
};

// ===== WebSocket =====
function connect(casesToExecute) {
    if (!stompClient) {
        stompClient = new StompJs.Client({ brokerURL: WS_URL });
    }
    stompClient.activate();
    if (executeButton) executeButton.disabled = true;

    stompClient.onConnect = () => {
        casesOnExecution = casesToExecute;
        stompClient.publish({
            destination: '/app/executeCases',
            body: JSON.stringify(casesToExecute)
        });
        subscribeExecution();
        subscribeCases();
    };
}

function subscribeExecution() {
    stompClient.subscribe('/topic/execution', message => {
        const content = JSON.parse(message.body);
        const progressCell = document.getElementById(content.name + '-progress');
        if (!progressCell) return;

        // Сохраняем шаг
        lastProgressStep[content.name] = {
            step: content.currentStep,
            link: content.link
        };

        // Обновляем ячейку прогресса
        progressCell.innerHTML = '';
        if (content.link) {
            const link = document.createElement('a');
            link.href = content.link;
            link.target = '_blank';
            link.textContent = content.currentStep;
            link.className = 'cases__select-link';
            progressCell.appendChild(link);
        } else {
            progressCell.textContent = content.currentStep;
        }
    });
}

function subscribeCases() {
    stompClient.subscribe('/topic/cases', message => {
        const content = JSON.parse(message.body);
        const caseName = content.name;
        const resultCell = document.getElementById(caseName + '-result');
        if (!resultCell) return;

        // Сохраняем результат
        const resultText = content.result;
        const className = resultText === 'PASSED' ? 'text-success' : 'text-danger';
        caseResults[caseName] = {
            text: resultText,
            className: className
        };

        // Обновляем ячейку результата
        resultCell.innerHTML = '';
        const resultSpan = document.createElement('span');
        resultSpan.textContent = resultText;
        resultSpan.className = className;
        resultSpan.style.cursor = 'pointer';
        resultSpan.addEventListener('click', () => getLogForCase(caseName));
        resultCell.appendChild(resultSpan);

        const row = resultCell.closest('tr');
        if (row) {
            row.classList.remove('bg-success', 'bg-danger');
            row.classList.add(resultText === 'PASSED' ? 'bg-success' : 'bg-danger');
        }

        // Обработка прогресса: если PASSED — очищаем прогресс, иначе оставляем последний шаг
        const progressCell = document.getElementById(caseName + '-progress');
        if (progressCell) {
            if (resultText === 'PASSED') {
                progressCell.textContent = '-';
                delete lastProgressStep[caseName];
            } else {
                const last = lastProgressStep[caseName];
                if (last) {
                    progressCell.innerHTML = '';
                    if (last.link) {
                        const link = document.createElement('a');
                        link.href = last.link;
                        link.target = '_blank';
                        link.textContent = last.step;
                        link.className = 'cases__select-link';
                        progressCell.appendChild(link);
                    } else {
                        progressCell.textContent = last.step;
                    }
                }
            }
        }

        // Удаляем из выполняемых
        const index = casesOnExecution.indexOf(caseName);
        if (index > -1) casesOnExecution.splice(index, 1);

        if (casesOnExecution.length === 0) {
            disconnect();
        }

        // Обновляем состояние кнопки экспорта
        updateExportButtonState();
    });
}

function disconnect() {
    if (executeButton) executeButton.disabled = false;
    if (stompClient) {
        stompClient.deactivate();
        console.log('🔌 Отключено');
    }
}

// ===== Закрытие логов =====
window.closeLogs = function() {
    const logsWrapper = document.getElementById('logs-wrapper');
    logsWrapper.style.display = 'none';
    logsWrapper.innerHTML = '';
};

// ===== Модальное окно (общие функции) =====
window.openModal = function(type, name) {
    const modal = document.getElementById('modal');
    modal.classList.add('modal--open');
    isModalOpened = true;

    if (type === 'validations') {
        document.getElementById('popup-body').innerHTML = '<p style="text-align:center;">🚧 Функция в разработке</p>';
        document.getElementById('popup-footer').innerHTML = '<button class="btn btn--primary" onclick="closeModal()">OK</button>';
        document.getElementById('popup-header').innerHTML = '➕ Создание Validations';
        // buildValidationsListPopup();
    } else if (type === 'marketplaces') {
        buildMarketplacePopup();
    } else if (type === 'marketplace-prices') {
        document.getElementById('popup-body').innerHTML = '<p style="text-align:center;">🚧 Функция в разработке</p>';
        document.getElementById('popup-footer').innerHTML = '<button class="btn btn--primary" onclick="closeModal()">OK</button>';
    }
};

window.closeModal = function() {
    const modal = document.getElementById('modal');
    modal.classList.remove('modal--open');
    isModalOpened = false;
};

// ===== Валидации =====
async function buildValidationsListPopup() {
    try {
        const data = await fetchJson(`${API_BASE}/validation/all`);
        const body = document.getElementById('popup-body');
        const footer = document.getElementById('popup-footer');

        if (!Array.isArray(data) || data.length === 0) {
            body.innerHTML = '<p style="text-align:center;color:#999;">📭 Нет валидаций</p>';
        } else {
            let html = `
                <table class="validations-table">
                    <thead>
                        <tr>
                            <th>⚙️</th>
                            <th>📁 Case</th>
                            <th>📌 Step</th>
                            <th>📍 Exec point</th>
                            <th>🔍 xPath</th>
                            <th>🔄 Operation</th>
                            <th>✅ Expected</th>
                        </tr>
                    </thead>
                    <tbody>
            `;
            data.forEach(item => {
                html += `
                    <tr>
                        <td><i class="fas fa-cog" style="color:var(--samsung-blue); cursor:pointer;"></i></td>
                        <td>${escapeHtml(item.caseConfig)}</td>
                        <td>${escapeHtml(item.step)}</td>
                        <td>${escapeHtml(item.executionPoint)}</td>
                        <td>${escapeHtml(item.field)}</td>
                        <td>${escapeHtml(item.operation)}</td>
                        <td>${escapeHtml(item.expectedValue)}</td>
                    </tr>
                `;
            });
            html += '</tbody></table>';
            body.innerHTML = html;
        }

        footer.innerHTML = '<button class="btn btn--outline" onclick="buildAddValidationPopup()">➕ Добавить валидацию</button>';
    } catch {
        document.getElementById('popup-body').innerHTML = '<p style="color:red;text-align:center;">❌ Ошибка загрузки</p>';
    }
}

window.buildAddValidationPopup = function() {
    const body = document.getElementById('popup-body');
    body.innerHTML = `
        <div class="form-group">
            <label>Name</label>
            <input type="text" class="form-control" id="val-name" placeholder="Например: Check price">
        </div>
        <div class="form-group">
            <label>Field (xPath)</label>
            <input type="text" class="form-control" id="val-field" placeholder="//div[@class='price']">
        </div>
        <div class="form-group">
            <label>Expected value</label>
            <input type="text" class="form-control" id="val-expected" placeholder="1000">
        </div>
        <div class="form-group">
            <label>Operation</label>
            <select class="form-control" id="val-operation">
                <option value="EQUALS">EQUALS</option>
                <option value="NOT_EQUALS">NOT_EQUALS</option>
                <option value="GREATER_THAN">GREATER_THAN</option>
                <option value="LESS_THAN">LESS_THAN</option>
                <option value="NOT_NULL">NOT_NULL</option>
                <option value="IS_NULL">IS_NULL</option>
            </select>
        </div>
        <div class="form-group">
            <label>Execution point</label>
            <select class="form-control" id="val-exec-point">
                <option value="AFTER_LOAD">AFTER_LOAD</option>
                <option value="BEFORE_NEXT">BEFORE_NEXT</option>
            </select>
        </div>
        <div class="form-group">
            <label>Case config</label>
            <input type="text" class="form-control" id="val-case" placeholder="Название кейса">
        </div>
        <div class="form-group">
            <label>Step</label>
            <input type="text" class="form-control" id="val-step" placeholder="Номер или имя шага">
        </div>
    `;
    document.getElementById('popup-footer').innerHTML = `
        <button class="btn btn--outline" onclick="closeModal()">✖️ Отмена</button>
        <button class="btn btn--primary" onclick="alert('Сохранение ещё не реализовано')">💾 Сохранить</button>
    `;
};

// ===== Marketplace popup =====
async function buildMarketplacePopup() {
    const body = document.getElementById('popup-body');
    const footer = document.getElementById('popup-footer');
    document.getElementById('popup-header').innerHTML = '🛍️ Товары в маркетплейсах';
    body.innerHTML = '<div style="text-align:center; padding:2rem;"><i class="fas fa-spinner fa-spin fa-3x"></i></div>';
    footer.innerHTML = '';

    try {
        const data = await fetchJson(`${API_BASE}/marketplaces`);
        body.innerHTML = `
            <div style="display:flex; flex-direction:column; gap:1rem; padding:1rem;">
                <div style="display:flex; align-items:center; gap:1rem; background:#f8f8f8; padding:1rem; border-radius:12px;">
                    <i class="fas fa-store" style="font-size:2rem; color:#1428A0;"></i>
                    <span style="font-size:1.2rem;">Halyk: <strong>${data.Halyk}</strong> товаров</span>
                </div>
                <div style="display:flex; align-items:center; gap:1rem; background:#f8f8f8; padding:1rem; border-radius:12px;">
                    <i class="fas fa-shopping-cart" style="font-size:2rem; color:#1428A0;"></i>
                    <span style="font-size:1.2rem;">Kaspi: <strong>${data.Kaspi}</strong> товаров</span>
                </div>
            </div>
        `;
        footer.innerHTML = '<button class="btn btn--primary" onclick="closeModal()">✖️ Закрыть</button>';
    } catch {
        body.innerHTML = '<p style="color:red; text-align:center;">❌ Ошибка загрузки данных</p>';
        footer.innerHTML = '<button class="btn btn--primary" onclick="closeModal()">✖️ Закрыть</button>';
    }
}

// ===== Перезагрузка конфигурации =====
window.reloadConfig = async function() {
    try {
        await fetchJson(`${API_BASE}/reinitialize`, { method: 'GET' });
        clearAllState();
        getCases();
        showStatus('✅ Конфигурация перезагружена', 'success');
    } catch {
        alert('❌ Ошибка при перезагрузке');
    }
};

// ===== Создание нового кейса =====
window.openCreateCaseModal = function() {
    buildEditCasePopup(null);
};

// ===== Редактирование кейса =====
async function openEditCaseModal(caseName) {
    try {
        const caseData = await fetchJson(`${API_BASE}/cases/${caseName}`);
        buildEditCasePopup(caseData);
    } catch (error) {
        alert('Не удалось загрузить данные кейса');
        console.error(error);
    }
}

function buildEditCasePopup(caseData) {
    const modal = document.getElementById('modal');
    modal.classList.add('modal--open');
    isModalOpened = true;

    const isNew = !caseData;
    document.getElementById('popup-header').innerHTML = isNew ? '➕ Создание нового кейса' : `✏️ Редактирование: ${caseData.name}`;

    const body = document.getElementById('popup-body');
    body.innerHTML = `
        <form id="edit-case-form">
            <div class="form-group">
                <label><i class="fas fa-tag"></i> Name</label>
                <input type="text" class="form-control" id="edit-name" value="${escapeHtml(caseData?.name || '')}" ${!isNew ? 'readonly' : ''} placeholder="Введите имя кейса">
            </div>

            <div class="form-group">
                <label><i class="fas fa-language"></i> Lang</label>
                <select class="form-control" id="edit-lang">
                    <option value="kz_ru" ${caseData?.lang === 'kz_ru' ? 'selected' : ''}>kz_ru</option>
                    <option value="kz_kz" ${caseData?.lang === 'kz_kz' ? 'selected' : ''}>kz_kz</option>
                </select>
            </div>

            <div class="form-group">
                <label><i class="fas fa-store-alt"></i> Store</label>
                <input type="text" class="form-control" id="edit-multistore" value="${escapeHtml(caseData?.multistore || '')}" placeholder="multistore">
            </div>

            <div class="form-group">
                <label><i class="fas fa-user"></i> Customer ID</label>
                <input type="text" class="form-control" id="edit-customerId" value="${escapeHtml(caseData?.customerId || '')}" placeholder="customerId">
            </div>

            <div class="form-group">
                <label><i class="fas fa-eye"></i> View</label>
                <input type="text" class="form-control" id="edit-view" value="${escapeHtml(caseData?.view || '')}" placeholder="desktop/mobile">
            </div>

            <div class="form-group">
                <label><i class="fas fa-truck"></i> Delivery Mode</label>
                <input type="text" class="form-control" id="edit-deliveryMode" value="${escapeHtml(caseData?.deliveryMode || '')}" placeholder="deliveryMode">
            </div>

            <div class="form-group">
                <label><i class="fas fa-credit-card"></i> Payment Mode</label>
                <input type="text" class="form-control" id="edit-paymentMode" value="${escapeHtml(caseData?.paymentMode || '')}" placeholder="paymentMode">
            </div>

            <div class="checkbox-group">
                <input type="checkbox" id="edit-clearCookies" ${caseData?.clearCookies ? 'checked' : ''}>
                <label for="edit-clearCookies"><i class="fas fa-cookie-bite"></i> Clear cookies</label>
            </div>

            <div class="checkbox-group">
                <input type="checkbox" id="edit-citiesRequired" ${caseData?.citiesValidationRequired ? 'checked' : ''}>
                <label for="edit-citiesRequired"><i class="fas fa-city"></i> citiesValidationRequired</label>
            </div>

            <h3><i class="fas fa-box"></i> Продукты</h3>
            <div id="products-container" class="dynamic-list"></div>
            <button type="button" class="add-item-btn" onclick="addProductItem()">
                <i class="fas fa-plus"></i> Добавить продукт
            </button>

            <h3 style="margin-top: 2rem;"><i class="fas fa-concierge-bell"></i> Сервисы</h3>
            <div id="services-container" class="dynamic-list"></div>
            <button type="button" class="add-item-btn" onclick="addServiceItem()">
                <i class="fas fa-plus"></i> Добавить сервис
            </button>
        </form>
    `;

    initProductsList(caseData?.productsToCart || []);
    initServicesList(caseData?.addedServices || []);

    const footer = document.getElementById('popup-footer');
    footer.innerHTML = `
        <button class="btn btn--outline" onclick="closeModal()">✖️ Отмена</button>
        <button class="btn btn--primary" onclick="${isNew ? 'createNewCase()' : `saveCaseEdit('${caseData.name}')`}">💾 Сохранить</button>
    `;
}

// ===== Создание нового кейса =====
window.createNewCase = async function() {
    const formData = collectFormData();
    if (!formData.name) {
        alert('Имя кейса обязательно');
        return;
    }

    try {
        const response = await fetch(`${API_BASE}/cases`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(formData)
        });

        if (!response.ok) {
            const error = await response.text();
            throw new Error(error);
        }

        closeModal();
        getCases();
        showStatus('✅ Кейс создан', 'success');
    } catch (error) {
        alert('Ошибка при создании: ' + error.message);
    }
};

// ===== Сохранение изменений кейса =====
window.saveCaseEdit = async function(caseName) {
    const formData = collectFormData();

    try {
        const response = await fetch(`${API_BASE}/cases/${caseName}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(formData)
        });

        if (!response.ok) {
            const error = await response.text();
            throw new Error(error);
        }

        closeModal();
        getCases();
        showStatus('✅ Кейс обновлён', 'success');
    } catch (error) {
        alert('Ошибка при сохранении: ' + error.message);
    }
};

// ===== Сбор данных из формы =====
function collectFormData() {
    const productItems = document.querySelectorAll('#products-container .dynamic-item');
    const products = [];
    productItems.forEach(item => {
        const sku = item.querySelector('.product-sku')?.value.trim();
        if (!sku) return;

        const priceVal = item.querySelector('.product-price')?.value.trim();
        const price = priceVal ? parseFloat(priceVal) : null;

        products.push({
            sku,
            qty: item.querySelector('.product-qty')?.value.trim() || '',
            price,
            deliveryMode: item.querySelector('.product-delivery')?.value.trim() || null
        });
    });

    const serviceItems = document.querySelectorAll('#services-container .dynamic-item');
    const services = [];
    serviceItems.forEach(item => {
        const type = item.querySelector('.service-type')?.value;
        const entrySku = item.querySelector('.service-entrySku')?.value;
        if (!type) return;
        const service = {
            type,
            entrySku: entrySku || null,
            serviceSku: null,
            brand: null,
            size: null,
            memory: null
        };
        if (type === 'TRADE_IN' || type === 'TRADE_UP') {
            service.serviceSku = item.querySelector('.service-serviceSku')?.value.trim() || null;
            service.brand = item.querySelector('.service-brand')?.value.trim() || null;
            service.size = item.querySelector('.service-size')?.value.trim() || null;
            service.memory = item.querySelector('.service-memory')?.value.trim() || null;
        }
        services.push(service);
    });

    return {
        name: document.getElementById('edit-name').value,
        lang: document.getElementById('edit-lang').value,
        multistore: document.getElementById('edit-multistore').value || null,
        customerId: document.getElementById('edit-customerId').value,
        view: document.getElementById('edit-view').value || null,
        deliveryMode: document.getElementById('edit-deliveryMode').value,
        paymentMode: document.getElementById('edit-paymentMode').value,
        clearCookies: document.getElementById('edit-clearCookies').checked,
        citiesValidationRequired: document.getElementById('edit-citiesRequired').checked,
        productsToCart: products,
        addedServices: services
    };
}

// === Продукты ===
function initProductsList(products) {
    const container = document.getElementById('products-container');
    container.innerHTML = '';
    products.forEach(prod => addProductItem(prod));
    if (products.length === 0) addProductItem();
}

function addProductItem(product = { sku: '', qty: '', price: '', deliveryMode: '' }) {
    const container = document.getElementById('products-container');
    const itemDiv = document.createElement('div');
    itemDiv.className = 'dynamic-item';
    itemDiv.innerHTML = `
        <div class="form-group">
            <label>SKU</label>
            <input type="text" class="form-control product-sku" value="${escapeHtml(product.sku || '')}" placeholder="SKU">
        </div>
        <div class="form-group">
            <label>Qty</label>
            <input type="text" class="form-control product-qty" value="${escapeHtml(product.qty || '')}" placeholder="Кол-во">
        </div>
        <div class="form-group">
            <label>Price</label>
            <input type="text" class="form-control product-price" value="${escapeHtml(product.price || '')}" placeholder="Цена">
        </div>
        <div class="form-group">
            <label>Delivery Mode</label>
            <input type="text" class="form-control product-delivery" value="${escapeHtml(product.deliveryMode || '')}" placeholder="deliveryMode">
        </div>
        <button type="button" class="remove-item-btn" onclick="this.closest('.dynamic-item').remove(); updateServiceSkuOptions()">
            <i class="fas fa-trash-alt"></i>
        </button>
    `;
    container.appendChild(itemDiv);
    itemDiv.querySelectorAll('input').forEach(inp => inp.addEventListener('input', updateServiceSkuOptions));
}

// === Сервисы ===
function initServicesList(services) {
    const container = document.getElementById('services-container');
    container.innerHTML = '';
    services.forEach(serv => addServiceItem(serv));
    if (services.length === 0) addServiceItem();
    updateServiceSkuOptions();
}

function addServiceItem(service = { type: 'TRADE_IN', entrySku: '', serviceSku: '', brand: '', size: '', memory: '' }) {
    const container = document.getElementById('services-container');
    const showExtra = (service.type === 'TRADE_IN' || service.type === 'TRADE_UP');

    const itemDiv = document.createElement('div');
    itemDiv.className = 'dynamic-item';
    itemDiv.innerHTML = `
        <div class="form-group">
            <label>Type</label>
            <select class="form-control service-type" onchange="toggleServiceFields(this)">
                <option value="TRADE_IN" ${service.type === 'TRADE_IN' ? 'selected' : ''}>TRADE_IN</option>
                <option value="TRADE_UP" ${service.type === 'TRADE_UP' ? 'selected' : ''}>TRADE_UP</option>
                <option value="SAMSUNG_CARE" ${service.type === 'SAMSUNG_CARE' ? 'selected' : ''}>SAMSUNG_CARE</option>
                <option value="INSTALLATION" ${service.type === 'INSTALLATION' ? 'selected' : ''}>INSTALLATION</option>
            </select>
        </div>
        <div class="form-group">
            <label>Entry SKU</label>
            <select class="form-control service-entrySku">
                <option value="">— выберите SKU —</option>
            </select>
        </div>
        <div class="form-group extra-field ${showExtra ? '' : 'hidden'}">
            <label>Service SKU</label>
            <input type="text" class="form-control service-serviceSku" value="${escapeHtml(service.serviceSku || '')}" placeholder="serviceSku">
        </div>
        <div class="form-group extra-field ${showExtra ? '' : 'hidden'}">
            <label>Brand</label>
            <input type="text" class="form-control service-brand" value="${escapeHtml(service.brand || '')}" placeholder="brand">
        </div>
        <div class="form-group extra-field ${showExtra ? '' : 'hidden'}">
            <label>Size</label>
            <input type="text" class="form-control service-size" value="${escapeHtml(service.size || '')}" placeholder="size">
        </div>
        <div class="form-group extra-field ${showExtra ? '' : 'hidden'}">
            <label>Memory</label>
            <input type="text" class="form-control service-memory" value="${escapeHtml(service.memory || '')}" placeholder="memory">
        </div>
        <button type="button" class="remove-item-btn" onclick="this.closest('.dynamic-item').remove(); updateServiceSkuOptions()">
            <i class="fas fa-trash-alt"></i>
        </button>
    `;
    container.appendChild(itemDiv);

    const entrySelect = itemDiv.querySelector('.service-entrySku');
    if (service.entrySku) {
        updateServiceSkuOptions();
        entrySelect.value = service.entrySku;
    } else {
        updateServiceSkuOptions();
    }
}

window.toggleServiceFields = function(select) {
    const item = select.closest('.dynamic-item');
    const type = select.value;
    const showExtra = (type === 'TRADE_IN' || type === 'TRADE_UP');
    item.querySelectorAll('.extra-field').forEach(f => {
        f.classList.toggle('hidden', !showExtra);
    });
};

// ===== Очистка всего состояния =====
function clearAllState() {
    selectedCases.clear();
    // Очищаем хранилища результатов
    for (let key in caseResults) delete caseResults[key];
    for (let key in lastProgressStep) delete lastProgressStep[key];
    for (let key in caseStartTimes) delete caseStartTimes[key];
    casesOnExecution = [];

    // Обновляем счётчик выбранных, если элемент уже существует
    const selectedCountSpan = document.querySelector('#selected-count');
    if (selectedCountSpan) selectedCountSpan.textContent = '0';
}

function updateServiceSkuOptions() {
    const productSkus = Array.from(document.querySelectorAll('.product-sku')).map(inp => inp.value.trim()).filter(v => v);
    const uniqueSkus = [...new Set(productSkus)];

    document.querySelectorAll('.service-entrySku').forEach(select => {
        const currentValue = select.value;
        select.innerHTML = '<option value="">— выберите SKU —</option>' +
            uniqueSkus.map(sku => `<option value="${escapeHtml(sku)}">${escapeHtml(sku)}</option>`).join('');
        if (currentValue && uniqueSkus.includes(currentValue)) {
            select.value = currentValue;
        }
    });
}

// ===== Вспомогательные функции =====
function escapeHtml(unsafe) {
    if (!unsafe) return '';
    return unsafe
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

function showStatus(message, type) {
    console.log(`[${type}] ${message}`);
}