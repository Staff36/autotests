(function() {
    // Элементы DOM
    const dropZone = document.getElementById('dropZone');
    const fileInput = document.getElementById('fileInput');
    const loadBtn = document.getElementById('loadBtn');
    const sendBtn = document.getElementById('sendBtn');
    const fileInfoDiv = document.getElementById('fileInfo');
    const fileNameSpan = document.getElementById('fileName');
    const clearFileBtn = document.getElementById('clearFileBtn');
    const statusDiv = document.getElementById('status');
    const uploadSection = document.getElementById('uploadSection');
    const resultsSection = document.getElementById('resultsSection');
    const tableContainer = document.getElementById('tableContainer');
    const doneBtn = document.getElementById('doneBtn');
    const mainTitle = document.getElementById('mainTitle');

    // Новые элементы для ручного режима
    const modeFileBtn = document.getElementById('modeFileBtn');
    const modeManualBtn = document.getElementById('modeManualBtn');
    const fileUploadArea = document.getElementById('fileUploadArea');
    const manualUploadArea = document.getElementById('manualUploadArea');
    const manualRowsContainer = document.getElementById('manualRowsContainer');
    const addRowBtn = document.getElementById('addRowBtn');

    // Проверка наличия всех необходимых элементов
    const requiredElements = [
        dropZone, fileInput, loadBtn, sendBtn, fileInfoDiv, fileNameSpan,
        clearFileBtn, statusDiv, uploadSection, resultsSection, tableContainer,
        doneBtn, mainTitle, modeFileBtn, modeManualBtn, fileUploadArea,
        manualUploadArea, manualRowsContainer, addRowBtn
    ];

    if (requiredElements.some(el => !el)) {
        console.error('Ошибка: не все элементы DOM найдены');
        return;
    }

    // Текущий выбранный файл и режим
    let selectedFile = null;
    let currentMode = 'file'; // 'file' или 'manual'

    const EXCEL_URL = 'http://localhost:9999/kaspi/excel-price';
    const MANUAL_URL = 'http://localhost:9999/kaspi/manual-price';

    // --- Вспомогательные функции ---
    function showStatus(message, type = 'info') {
        statusDiv.textContent = message;
        statusDiv.className = 'status';
        if (type === 'success') statusDiv.classList.add('success');
        if (type === 'error') statusDiv.classList.add('error');
    }

    function clearStatus() {
        statusDiv.textContent = '';
        statusDiv.className = 'status';
    }

    // Проверка, является ли файл Excel (по имени или MIME)
    function isExcelFile(file) {
        const allowedExtensions = ['.xls', '.xlsx', '.csv'];
        const allowedMimes = [
            'application/vnd.ms-excel',
            'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
            'text/csv',
            'application/csv'
        ];
        const fileName = file.name.toLowerCase();
        const extMatch = allowedExtensions.some(ext => fileName.endsWith(ext));
        const mimeMatch = allowedMimes.includes(file.type);
        return extMatch || mimeMatch;
    }

    // Обработка выбранного файла (drag или input)
    function handleFile(file) {
        if (!file) return;

        if (!isExcelFile(file)) {
            showStatus('Ошибка: выберите файл Excel (.xls, .xlsx, .csv)', 'error');
            fileInput.value = '';
            return;
        }

        selectedFile = file;
        fileNameSpan.textContent = file.name;
        fileInfoDiv.style.display = 'flex';
        validateSendButton();
        clearStatus();
    }

    // Сброс выбранного файла
    function clearFile() {
        selectedFile = null;
        fileInfoDiv.style.display = 'none';
        fileNameSpan.textContent = '';
        fileInput.value = '';
        validateSendButton();
        clearStatus();
    }

    // --- Функции для ручного режима ---
    function createManualRow(sku = '', kaspi = '') {
        const rowDiv = document.createElement('div');
        rowDiv.className = 'manual-row';

        const skuInput = document.createElement('input');
        skuInput.type = 'text';
        skuInput.className = 'sku-input';
        skuInput.placeholder = 'SKU';
        skuInput.value = sku;

        const kaspiInput = document.createElement('input');
        kaspiInput.type = 'text';
        kaspiInput.className = 'kaspi-input';
        kaspiInput.placeholder = 'Kaspi ID';
        kaspiInput.value = kaspi;

        const removeBtn = document.createElement('button');
        removeBtn.className = 'remove-row-btn';
        removeBtn.title = 'Удалить';
        removeBtn.innerHTML = '✕';
        removeBtn.addEventListener('click', () => {
            rowDiv.remove();
            validateSendButton();
        });

        // При изменении полей проверяем, можно ли активировать кнопку отправки
        [skuInput, kaspiInput].forEach(input => {
            input.addEventListener('input', validateSendButton);
        });

        rowDiv.appendChild(skuInput);
        rowDiv.appendChild(kaspiInput);
        rowDiv.appendChild(removeBtn);

        return rowDiv;
    }

    function addManualRow(sku = '', kaspi = '') {
        const row = createManualRow(sku, kaspi);
        manualRowsContainer.appendChild(row);
        validateSendButton();
    }

    function clearManualRows() {
        manualRowsContainer.innerHTML = '';
    }

    // Сбор данных из ручного режима
    function collectManualData() {
        const rows = document.querySelectorAll('.manual-row');
        const data = {};
        rows.forEach(row => {
            const sku = row.querySelector('.sku-input').value.trim();
            const kaspi = row.querySelector('.kaspi-input').value.trim();
            if (sku && kaspi) {
                data[sku] = kaspi;
            }
        });
        return data;
    }

    // Проверка валидности данных для отправки
    function validateSendButton() {
        if (currentMode === 'file') {
            sendBtn.disabled = !selectedFile;
        } else {
            const data = collectManualData();
            sendBtn.disabled = Object.keys(data).length === 0;
        }
    }

    // Переключение режимов
    function setMode(mode) {
        currentMode = mode;
        if (mode === 'file') {
            modeFileBtn.classList.add('active');
            modeManualBtn.classList.remove('active');
            fileUploadArea.classList.remove('hidden');
            manualUploadArea.classList.add('hidden');
            clearManualRows(); // очищаем ручные данные при переходе в файловый режим
            // Не сбрасываем файл, чтобы сохранить выбранный, если он есть
        } else {
            modeFileBtn.classList.remove('active');
            modeManualBtn.classList.add('active');
            fileUploadArea.classList.add('hidden');
            manualUploadArea.classList.remove('hidden');
            clearFile(); // сбрасываем файл при переходе в ручной режим
            // Если нет ни одной строки, добавляем одну пустую
            if (manualRowsContainer.children.length === 0) {
                addManualRow();
            }
        }
        validateSendButton();
        clearStatus();
    }

    // --- Функции для отображения результатов ---
    function renderTable(data) {
        if (!Array.isArray(data) || data.length === 0) {
            return '<p style="text-align: center; padding: 2rem; color: #64748b;">Нет данных для отображения</p>';
        }

        const headers = ['SKU', 'Kaspi Id', 'Best price', 'Our price', 'Our pos-n', 'Comment'];

        let tableHtml = '<table><thead><tr>';
        headers.forEach(header => {
            tableHtml += `<th>${escapeHtml(header)}</th>`;
        });
        tableHtml += '</tr></thead><tbody>';

        data.forEach(item => {
            let rowClass = '';
            const comment = item.comment || '';
            const commentLower = comment.toLowerCase();

            if (commentLower.includes('error')) {
                rowClass = 'row-error';
            } else if (commentLower.includes('wrong')) {
                rowClass = 'row-wrong';
            }

            tableHtml += `<tr class="${rowClass}">`;
            tableHtml += `<td>${escapeHtml(item.sku || '')}</td>`;
            tableHtml += `<td>${escapeHtml(item.kaspiId || '')}</td>`;

            const bestPrice = item.bestPrice !== null && item.bestPrice !== undefined
                ? Number(item.bestPrice).toLocaleString('ru-RU')
                : '';
            tableHtml += `<td>${escapeHtml(bestPrice)}</td>`;

            let ourPrice = '';
            if (item.ourPrice === null || item.ourPrice === undefined) {
                ourPrice = '<span class="text-muted">—</span>';
            } else {
                ourPrice = escapeHtml(Number(item.ourPrice).toLocaleString('ru-RU'));
            }
            tableHtml += `<td>${ourPrice}</td>`;

            const ourPosition = item.ourPosition !== null && item.ourPosition !== undefined
                ? item.ourPosition
                : '';
            tableHtml += `<td>${escapeHtml(String(ourPosition))}</td>`;
            tableHtml += `<td>${escapeHtml(comment)}</td>`;
            tableHtml += '</tr>';
        });

        tableHtml += '</tbody></table>';
        return tableHtml;
    }

    function escapeHtml(text) {
        if (text === null || text === undefined) return '';
        const div = document.createElement('div');
        div.textContent = String(text);
        return div.innerHTML;
    }

    function showUploadSection() {
        uploadSection.classList.remove('hidden');
        resultsSection.classList.add('hidden');
        mainTitle.textContent = '📎 Загрузить данные';
        tableContainer.innerHTML = '';
        // Возвращаемся в файловый режим и сбрасываем все данные
        setMode('file');
        clearFile();      // сбрасываем файл
        clearManualRows(); // дополнительно очищаем ручные строки (на случай, если они остались)
    }

    function showResultsSection(data) {
        uploadSection.classList.add('hidden');
        resultsSection.classList.remove('hidden');
        mainTitle.textContent = '📊 Результаты обработки';
        tableContainer.innerHTML = renderTable(data);
    }

    // --- Обработчики событий ---

    // Переключение режимов
    modeFileBtn.addEventListener('click', () => setMode('file'));
    modeManualBtn.addEventListener('click', () => setMode('manual'));

    // Добавление строки в ручном режиме
    addRowBtn.addEventListener('click', () => addManualRow());

    // Загрузка файла
    dropZone.addEventListener('click', () => fileInput.click());
    loadBtn.addEventListener('click', () => fileInput.click());

    fileInput.addEventListener('change', (e) => {
        const file = e.target.files[0];
        if (file) {
            handleFile(file);
        }
    });

    // Drag & Drop
    ['dragenter', 'dragover', 'dragleave', 'drop'].forEach(eventName => {
        dropZone.addEventListener(eventName, (e) => {
            e.preventDefault();
            e.stopPropagation();
        });
    });

    dropZone.addEventListener('dragenter', () => dropZone.classList.add('dragover'));
    dropZone.addEventListener('dragover', () => dropZone.classList.add('dragover'));
    dropZone.addEventListener('dragleave', () => dropZone.classList.remove('dragover'));
    dropZone.addEventListener('drop', (e) => {
        dropZone.classList.remove('dragover');
        const files = e.dataTransfer.files;
        if (files.length > 0) {
            handleFile(files[0]);
        }
    });

    // Очистка файла
    clearFileBtn.addEventListener('click', clearFile);

    // Кнопка "Готово"
    doneBtn.addEventListener('click', showUploadSection);

    // Отправка
    sendBtn.addEventListener('click', async () => {
        if (currentMode === 'file') {
            if (!selectedFile) {
                showStatus('Сначала выберите файл', 'error');
                return;
            }
        } else {
            const manualData = collectManualData();
            if (Object.keys(manualData).length === 0) {
                showStatus('Заполните хотя бы одну пару SKU и Kaspi ID', 'error');
                return;
            }
        }

        sendBtn.disabled = true;
        const originalText = sendBtn.textContent;
        sendBtn.textContent = 'Отправка...';

        try {
            let response;
            if (currentMode === 'file') {
                const formData = new FormData();
                formData.append('file', selectedFile);
                response = await fetch(EXCEL_URL, {
                    method: 'POST',
                    body: formData
                });
            } else {
                const manualData = collectManualData();
                response = await fetch(MANUAL_URL, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify(manualData)
                });
            }

            if (!response.ok) {
                const errorText = await response.text();
                throw new Error(`Ошибка сервера: ${response.status} ${response.statusText}\n${errorText}`);
            }

            const data = await response.json();
            showResultsSection(data);

        } catch (error) {
            console.error('Ошибка отправки:', error);
            showStatus(`❌ Ошибка: ${error.message}`, 'error');
        } finally {
            sendBtn.disabled = false;
            sendBtn.textContent = originalText;
        }
    });

    // Инициализация: показываем секцию загрузки в файловом режиме
    showUploadSection();
})();