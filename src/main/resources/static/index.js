let cases = null;
let casesOnExecution = [];
let executeButton = null;
let stompClient = null;
let isModalOpened = false;
window.onload = function () {
    getCases();
}

function subscribeCases() {
    stompClient.subscribe('/topic/cases', (caseResult) => {
        let content = JSON.parse(caseResult.body);
        let resultElement = document.getElementById(content.name + '-result');
        resultElement.firstChild.remove();
        let progressElement = document.getElementById(content.name + '-progress');
        progressElement.lastChild.remove();
        progressElement.appendChild(document.createTextNode('-'));
        let result = content.result;
        let resultDiv = document.createElement('div');
        resultDiv.appendChild(document.createTextNode(result))
        resultDiv.setAttribute('onClick', 'getLogForCase(' + content.name + ')');
        resultDiv.setAttribute('class', 'logs-link')
        resultElement.appendChild(resultDiv)
        if (result === 'PASSED') {
            resultElement.parentElement.style.backgroundColor = '#b8ffb1'
            let checkbox = document.getElementById(content.name);
            checkbox.checked = false;
        } else {

            resultElement.parentElement.style.backgroundColor = '#ffbebe'
        }

        for (var i = casesOnExecution.length - 1; i >= 0; i--) {
            if (casesOnExecution[i] === content.name) {
                casesOnExecution.splice(i, 1);
            }
        }
        if (casesOnExecution.length < 1) {
            disconnect();
        }
    });
}

function subscribeExecution() {
    stompClient.subscribe('/topic/execution', (caseResult) => {
        let content = JSON.parse(caseResult.body);
        let resultElement = document.getElementById(content.name + '-progress');
        resultElement.lastChild.remove();
        let result = content.currentStep;
        if (content.link) {
            let link = document.createElement('a');
            link.setAttribute('href', content.link);
            link.setAttribute('target', "_blank");
            link.appendChild(document.createTextNode(result));
            resultElement.appendChild(link);
        } else {
            resultElement.appendChild(document.createTextNode(result));
        }
    });
}

function subscribeMarketplaceExecution(element) {
    if (!stompClient) {
        stompClient = new StompJs.Client({
            brokerURL: 'ws://localhost:9999/websocket'
        });
    }
    stompClient.activate();
    stompClient.onConnect = (frame) => {
        stompClient.publish({
            destination: "/app/marketplace",
        });
        stompClient.subscribe('/topic/marketplaces', (marketplaceResult) => {
            if (element.lastChild !== null) {
                element.lastChild.remove();
            }
            element.appendChild(document.createTextNode(marketplaceResult.body));
        });
    };


}

function connect(casesToExecute) {
    if (!stompClient) {
        stompClient = new StompJs.Client({
            brokerURL: 'ws://localhost:9999/websocket'
        });
    }
    stompClient.activate();
    executeButton.disabled = true;
    stompClient.onConnect = (frame) => {
        casesOnExecution = casesToExecute;
        stompClient.publish({
            destination: "/app/executeCases",
            body: JSON.stringify(casesToExecute)
        });
        subscribeExecution();
        subscribeCases();
    };

}

function disconnect() {
    executeButton.disabled = false;
    stompClient.deactivate();
    console.log("Disconnected");
}


function getCases() {
    getJson('http://localhost:9999/cases', function (status, data) {
        cases = data;
        tableCreate(data);
    });
}

function getJson(url, callback) {
    const xhr = new XMLHttpRequest();
    xhr.open('GET', url, true);
    xhr.responseType = 'json';
    xhr.onload = function () {
        callback(xhr.status, xhr.response);
    };
    xhr.send();
}

function getProductsLabelForCase(caseConfig) {
    let products = '';
    if (!caseConfig.productsToCart) {
        return products;
    }
    caseConfig.productsToCart.forEach(product => {
        products = products + '[' + product.sku + ' : ' + product.qty + '] ';
    })
    return products;
}

function getAddedServiceLabelForCase(caseConfig) {
    let addedServices = '';
    if (!caseConfig.addedServices) {
        return addedServices;
    }
    caseConfig.addedServices.forEach(addedService => {
        addedServices = addedServices + '[' + addedService.type + '] ';
    })
    return addedServices;
}

function tableCreate(casesData) {
    let existedTable = document.getElementById('cases');
    if (existedTable) {
        cases = casesData;
        existedTable.remove();
        document.getElementById('bottom-frame').remove()
    }
    let existedBottomFrame = document.getElementById('bottom-frame');
    if (existedBottomFrame) {
        existedBottomFrame.remove();
    }

    const caseWrapper = document.getElementById('case-wrapper');
    const casesFrame = document.createElement('div');
    casesFrame.setAttribute('class', 'cases-table')
    const tbl = document.createElement('table');
    tbl.setAttribute('id', 'cases')
    tbl.setAttribute('border', '1');
    tbl.style.width = '100%';
    tbl.setAttribute('style', 'width: 100%; border-collapse: collapse;')
    const thead = document.createElement('thead');
    thead.style.backgroundColor = '#b4ccff';
    thead.style.height = '30px';
    const headTr = document.createElement('tr');
    addTableCell(headTr, 'th', 'Execute');
    addTableCell(headTr, 'th', 'Start time', "display: none;");
    addTableCell(headTr, 'th', 'Name');
    addTableCell(headTr, 'th', 'Lang');
    addTableCell(headTr, 'th', 'Multistore');
    addTableCell(headTr, 'th', 'Customer');
    addTableCell(headTr, 'th', 'View');
    addTableCell(headTr, 'th', 'Delivery mode');
    addTableCell(headTr, 'th', 'Payment mode');
    addTableCell(headTr, 'th', 'Products');
    addTableCell(headTr, 'th', 'Services');
    addTableCell(headTr, 'th', 'Result');
    addTableCell(headTr, 'th', 'Progress');
    thead.appendChild(headTr);
    tbl.appendChild(thead);
    const tbdy = document.createElement('tbody');

    for (var i = 0; i < cases.length; i++) {
        const tr = document.createElement('tr');
        createCheckbox(tr, cases[i].name);
        let startTimeCell = addTableCellWithId(tr, 'td', '-', cases[i].name + '-time');
        startTimeCell.setAttribute('style', 'display: none;');
        addTableCell(tr, 'td', cases[i].name, 'text-align: start');
        addTableCell(tr, 'td', cases[i].lang);
        let multistore = cases[i].multistore === null ? '-' : cases[i].multistore;
        addTableCell(tr, 'td', multistore);
        addTableCell(tr, 'td', cases[i].customerId, 'text-align: start');
        let view = cases[i].view === null ? '-' : cases[i].view;
        addTableCell(tr, 'td', view);
        addTableCell(tr, 'td', cases[i].deliveryMode);
        addTableCell(tr, 'td', cases[i].paymentMode);
        addTableCell(tr, 'td', getProductsLabelForCase(cases[i]));
        addTableCell(tr, 'td', getAddedServiceLabelForCase(cases[i]));
        addTableCellWithId(tr, 'td', '-', cases[i].name + '-result');
        addTableCellWithId(tr, 'td', '-', cases[i].name + '-progress');
        // let actionsCell = document.createElement('td');
        // actionsCell.setAttribute('class', 'cell');
        // let setupCase = document.createElement('img');
        // setupCase.setAttribute('src', 'http://localhost:9999/static/setup.png')
        // setupCase.setAttribute('onClick', "openModal('add-case', '" + cases[i].name + "')");
        // setupCase.setAttribute('class', 'setup-btn')
        // actionsCell.appendChild(setupCase);
        // tr.appendChild(actionsCell);
        tbdy.appendChild(tr);
        
    }
    tbl.appendChild(tbdy);
    casesFrame.appendChild(tbl);
    caseWrapper.appendChild(casesFrame);
    let bottomFrame = document.createElement('div')
    bottomFrame.setAttribute('class', 'bottom-frame');
    bottomFrame.setAttribute('id', 'bottom-frame');
    let selectFrame = document.createElement('div');
    let selectAll = document.createElement('a');
    selectAll.appendChild(document.createTextNode('SELECT ALL'));
    selectAll.setAttribute('onclick', 'checkAll(true)');
    selectAll.setAttribute('class', 'selects')
    let unselectAll = document.createElement('a');
    unselectAll.appendChild(document.createTextNode('UNSELECT ALL'));
    unselectAll.setAttribute('onclick', 'checkAll(false)');
    unselectAll.setAttribute('class', 'selects')
    let btnFrame = document.createElement('div')
    btnFrame.setAttribute('class', 'btn-frame');
    executeButton = document.createElement('button');
    executeButton.setAttribute('class', 'execute-btn');
    executeButton.setAttribute('id', 'executeButton');
    executeButton.appendChild(document.createTextNode('EXECUTE'));
    executeButton.setAttribute('onclick', 'executeSelectedCases()');
    let resetButton = document.createElement('button');
    resetButton.setAttribute('class', 'reset-btn');
    resetButton.setAttribute('id', 'executeButton');
    resetButton.appendChild(document.createTextNode('RESET'));
    resetButton.setAttribute('onclick', 'getCases()');

    if (casesOnExecution && casesOnExecution.length > 0) {
        executeButton.disabled = true;
    }

    casesFrame.appendChild(bottomFrame);
    bottomFrame.appendChild(selectFrame);
    bottomFrame.appendChild(btnFrame)
    btnFrame.appendChild(resetButton);
    btnFrame.appendChild(executeButton)
    selectFrame.appendChild(unselectAll);
    selectFrame.appendChild(selectAll);
}

function executeSelectedCases() {
    let casesToExecute = [];
    let currentDate = new Date();
    for (let i = 0; i < cases.length; i++) {
        let checkbox = document.getElementById(cases[i].name);
        if (checkbox.checked) {
            let startDateElement = document.getElementById(cases[i].name + '-time');
            startDateElement.innerHTML = '';
            startDateElement.appendChild(document.createTextNode(currentDate.toISOString()));
            checkbox.parentElement.parentElement.style.backgroundColor = '#ffffff'
            casesToExecute.push(cases[i].name);
            let resultElement = document.getElementById(cases[i].name + '-result');
            resultElement.innerHTML = '';
            let spinner = document.createElement('img');
            spinner.setAttribute('src', 'http://localhost:9999/static/spinner.gif')
            spinner.width = 20;
            spinner.height = 20;
            spinner.alt = 'loading';
            resultElement.appendChild(spinner);
        }
    }
    if (casesToExecute.length > 0) {
        executeButton.disabled = true;
        connect(casesToExecute);
    }
}

function checkAll(value) {
    if (cases === null) {
        return;
    }
    for (let i = 0; i < cases.length; i++) {
        let caseChecbox = document.getElementById(cases[i].name);
        caseChecbox.checked = value;

    }
}

function getLogForCase(caseName) {
    let startDateElement = document.getElementById(caseName.id + '-time');
    let url = 'http://localhost:9999/logs?case=' + caseName.id + '&start=' + startDateElement.innerHTML;
    getJson(url, function (status, data) {
        let logsWrapper = document.getElementById('logs-wrapper');
        while (logsWrapper.lastChild) {
            logsWrapper.lastChild.remove();
        }
        let logsHeader = document.createElement('H2');
        logsHeader.setAttribute('class', 'logs-header');
        logsHeader.appendChild(document.createTextNode('LOGS FOR: ' + caseName.id))
        let logsBody = document.createElement('div');
        logsWrapper.appendChild(logsHeader);
        logsWrapper.appendChild(logsBody);
        logsBody.setAttribute('class', 'logs-body')

        for (let i = 0; i < data.length; i++) {
            let logLine = document.createElement('p');
            logLine.appendChild(document.createTextNode(data[i]));
            logsBody.appendChild(logLine);
        }
    });
}

function createCheckbox(tr, id) {
    let checkbox = document.createElement('input');
    checkbox.setAttribute('type', 'checkbox');
    checkbox.setAttribute('id', id);
    checkbox.setAttribute('name', id);
    const td = document.createElement('td');
    td.appendChild(checkbox);
    tr.appendChild(td);
}

function addTableCell(tr, tag, value, style) {
    const cell = document.createElement(tag);
    cell.appendChild(document.createTextNode(value));
    cell.setAttribute('class', 'cell')
    if (style) {
        cell.setAttribute('style', style);
    }
    tr.appendChild(cell);
    return cell;
}

function addTableCellWithId(tr, tag, value, id) {
    const cell = document.createElement(tag);
    cell.setAttribute('id', id)
    cell.appendChild(document.createTextNode(value));
    tr.appendChild(cell);
    return cell;
}

function openModal(type, name) {
    if (!isModalOpened) {
        $('.popup-bg').fadeIn(100);
        isModalOpened = true;
    }
    if (type === 'validations') {
        buildValidationsListPopup()
    } else if (type === 'add-validation') {
        buildAddValidationPopup();
    } else if (type === 'add-case'){
        buildAddCasePopup(name)
    } else if (type == 'setup-case') {
        buildSetupCasePopup(name);
    } else if (type === 'marketplaces') {
        buildMarketplacePopup(name)
    }
}

function reloadConfig() {
    getJson('http://localhost:9999/reinitialize', function (status, data) {
        if (status === 200) {
            getCases();
        } else {
            alert("error!")
        }
    });
}

function closeModal() {
    if (isModalOpened) {
        $('.popup-bg').fadeOut(100);
        isModalOpened = false;
    }
}

function clearPopup() {
    while (document.getElementById('popup-body').lastChild) {
        document.getElementById('popup-body').lastChild.remove();
    }
    while (document.getElementById('popup-footer').lastChild) {
        document.getElementById('popup-footer').lastChild.remove();
    }
}

function buildValidationsListPopup() {
    getJson('http://localhost:9999/validation/all', function (status, data) {
        clearPopup();
        document.getElementById('popup-header').innerHTML = 'Validations list';
        if (status !== 200) {
            document.getElementById('popup-body').innerHTML = '<div style="color:red; width: 100%; text-align: center">Request error</div>';
        }
        if (data.length > 0) {
            document.getElementById('popup-body').innerHTML = '<table class="validations-table-tr"><thead><tr id="validations-table-head" class="validations-table-tr"><td class="validations-table-td">SetUp</td><td class="validations-table-td">Case</td><td class="validations-table-td">Step</td><td class="validations-table-td">Exec point</td><td class="validations-table-td">xPath</td><td class="validations-table-td">Operation</td><td class="validations-table-td">Expected</td></tr></thead><tbody id="validations-table-body"></tbody>';
            let tableBody = document.getElementById('validations-table-body');
            for (var i = 0; i < cases.length; i++) {
                const tr = document.createElement('tr');
                tr.setAttribute('class', 'validations-table-tr');
                let setupBtn = document.createElement('img');
                setupBtn.setAttribute('src', 'http://localhost:9999/static/setup.png')
                setupBtn.setAttribute('class', 'setup-btn');
                let btnCell = document.createElement('td');
                btnCell.appendChild(setupBtn);
                btnCell.setAttribute('class', 'validations-table-td')
                tr.appendChild(btnCell);
                let cell = addTableCell(tr, 'td', data[i].caseConfig);
                cell.setAttribute('class', 'validations-table-td');
                cell = addTableCell(tr, 'td', data[i].step);
                cell.setAttribute('class', 'validations-table-td');
                cell = addTableCell(tr, 'td', data[i].executionPoint);
                cell.setAttribute('class', 'validations-table-td');
                cell = addTableCell(tr, 'td', data[i].field);
                cell.setAttribute('class', 'validations-table-td');
                cell = addTableCell(tr, 'td', data[i].operation);
                cell.setAttribute('class', 'validations-table-td');
                cell = addTableCell(tr, 'td', data[i].expectedValue);
                cell.setAttribute('class', 'validations-table-td');
                tableBody.appendChild(tr);
            }
        } else {
            document.getElementById('popup-body').innerHTML = '<div style="color:red; width: 100%; text-align: center">No validations found</div>';
        }
        document.getElementById('popup-footer').innerHTML = '<button onclick="buildAddValidationPopup()" class="menu-btn">Add validation</button>';
    });
}

function buildAddValidationPopup() {
    clearPopup();
    document.getElementById('popup-header').innerHTML = 'Validations list';
    let form = `
        <div class="rendered-form">
            <div class="formbuilder-text form-group field-text-1758090760631">
                <label for="text-1758090760631" class="formbuilder-text-label">Name</label>
                <input type="text" class="form-control" name="text-1758090760631" access="false" id="text-1758090760631">
            </div>
            <div class="formbuilder-text form-group field-text-1758090824245">
                <label for="text-1758090824245" class="formbuilder-text-label">Field</label>
                <input type="text" class="form-control" name="text-1758090824245" access="false" id="text-1758090824245">
            </div>
            <div class="formbuilder-text form-group field-text-1758090847418">
                <label for="text-1758090847418" class="formbuilder-text-label">Expected value</label>
                <input type="text" class="form-control" name="text-1758090847418" access="false" id="text-1758090847418">
            </div>
            <div class="formbuilder-select form-group field-select-1758090869945">
                <label for="select-1758090869945" class="formbuilder-select-label">Operation</label>
                <select class="form-control" name="select-1758090869945" id="select-1758090869945">
                    <option value="EQUALS" selected="true" id="select-1758090869945-0">EQUALS</option>
                    <option value="NOT_EQUALS" id="select-1758090869945-1">NOT_EQUALS</option>
                    <option value="GREATER_THAN" id="select-1758090869945-2">GREATER_THAN</option>
                    <option value="LESS_THAN" id="select-1758090869945-3">LESS_THAN</option>
                    <option value="NOT_NULL" id="select-1758090869945-4">NOT_NULL</option>
                    <option value="IS_NULL" id="select-1758090869945-5">IS_NULL</option>
                </select>
            </div>
            <div class="formbuilder-select form-group field-select-1758090995084">
                <label for="select-1758090995084" class="formbuilder-select-label">Execution point</label>
                <select class="form-control" name="select-1758090995084" id="select-1758090995084">
                    <option value="AFTER_LOAD" selected="true" id="select-1758090995084-0">AFTER_LOAD</option>
                    <option value="BEFORE_NEXT" id="select-1758090995084-1">BEFORE_NEXT</option>
                </select>
            </div>
            <div class="formbuilder-text form-group field-text-1758091020413">
                <label for="text-1758091020413" class="formbuilder-text-label">Case config</label>
                <input type="text" class="form-control" name="text-1758091020413" access="false" id="text-1758091020413">
            </div>
            <div class="formbuilder-text form-group field-text-1758091139108">
                <label for="text-1758091139108" class="formbuilder-text-label">Step</label>
                <input type="text" class="form-control" name="text-1758091139108" access="false" id="text-1758091139108">
            </div>
        </div>`;

    document.getElementById('popup-body').innerHTML = form;
    document.getElementById('popup-footer').innerHTML = '<button onclick="closeModal()" class="menu-btn">Close modal</button>';
}

function buildAddCasePopup(caseName) {
    
    getJson('http://localhost:9999/cases/' + caseName, function (status, data) {
        if (status !== 200) {
            document.getElementById('popup-body').innerHTML = '<div style="color:red; width: 100%; text-align: center">Request error</div>';
        }
        
    });

}

function buildSetupCasePopup(caseName) {
    getJson('http://localhost:9999/cases/' + caseName, function (status, data) {
        let popupBody = document.getElementById('popup-body');
        if (status !== 200) {
            popupBody.innerHTML = '<div style="color:red; width: 100%; text-align: center">Request error</div>';
        } else {
            clearPopup();
            document.getElementById('popup-header').innerHTML = 'Setup case: ' + caseName;

        }

    });
}

function buildMarketplacePopup(caseName) {
    clearPopup();
    let popupBody = document.getElementById('popup-body');
    let executionElement = document.createElement('div');
    executionElement.setAttribute('id', 'marketplace-execution');
    executionElement.setAttribute('style', 'display: flex; flex-direction: column; justify-self: center;');
    subscribeMarketplaceExecution(executionElement)

    let spinner = document.createElement('img');
    spinner.setAttribute('src', 'http://localhost:9999/static/spinner.gif')
    spinner.width = 100;
    spinner.height = 100;
    spinner.alt = 'loading';
    spinner.setAttribute('style', 'display: flex; flex-direction: column; justify-self: center;');
    popupBody.appendChild(spinner);
    popupBody.appendChild(executionElement);

    getJson('http://localhost:9999/marketplaces', function (status, data) {
        while (popupBody.lastChild != null) {
            popupBody.lastChild.remove();
        }
        if (status !== 200) {
            popupBody.innerHTML = '<div style="color:red; width: 100%; text-align: center">Request error</div>';
        } else {

            document.getElementById('popup-header').innerHTML = 'Marketplaces: ';
            popupBody.innerHTML = '<div style="margin-left: 20px; display: flex; flex-direction: column;">' +
                '   <div>Halyk: ' + data.Halyk + ' products available</div>' +
                '   <div>Kaspi: ' + data.Kaspi + ' products available</div>' +
                '</div>';
        }

    });
}
