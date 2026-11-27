-- 部门表
CREATE TABLE IF NOT EXISTS department (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    parent_id BIGINT DEFAULT NULL,
    manager VARCHAR(50),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 员工表
CREATE TABLE IF NOT EXISTS employee (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    dept_id BIGINT,
    position VARCHAR(50),
    phone VARCHAR(20),
    hire_date DATE,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

-- 供应商表
CREATE TABLE IF NOT EXISTS supplier (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(50),
    credit_level VARCHAR(10) DEFAULT 'C',
    register_date DATE,
    address VARCHAR(500),
    contact_person VARCHAR(50),
    contact_phone VARCHAR(20),
    bank_account VARCHAR(50),
    status INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

-- 采购订单表
CREATE TABLE IF NOT EXISTS purchase_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) NOT NULL,
    supplier_id BIGINT,
    employee_id BIGINT,
    dept_id BIGINT,
    amount DECIMAL(15,2),
    order_date DATE,
    status VARCHAR(20) DEFAULT '已审批',
    description VARCHAR(500),
    category VARCHAR(50),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

-- 入库单表
CREATE TABLE IF NOT EXISTS receiving_note (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    note_no VARCHAR(50) NOT NULL,
    order_id BIGINT,
    receive_date DATE,
    quantity DECIMAL(15,2),
    amount DECIMAL(15,2),
    checker VARCHAR(50),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 发票表
CREATE TABLE IF NOT EXISTS invoice (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_no VARCHAR(50) NOT NULL,
    order_id BIGINT,
    invoice_date DATE,
    amount DECIMAL(15,2),
    tax_amount DECIMAL(15,2),
    status VARCHAR(20) DEFAULT '已收到',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 付款表
CREATE TABLE IF NOT EXISTS payment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_no VARCHAR(50) NOT NULL,
    order_id BIGINT,
    invoice_id BIGINT,
    amount DECIMAL(15,2),
    pay_date DATE,
    pay_method VARCHAR(20) DEFAULT '银行转账',
    approver VARCHAR(50),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 合同表
CREATE TABLE IF NOT EXISTS contract (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    contract_no VARCHAR(50) NOT NULL,
    supplier_id BIGINT,
    amount DECIMAL(15,2),
    sign_date DATE,
    expire_date DATE,
    terms TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 风险结果表
CREATE TABLE IF NOT EXISTS risk_result (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    risk_score DECIMAL(5,2) DEFAULT 0,
    risk_level VARCHAR(20),
    risk_tags VARCHAR(500),
    rule_detail TEXT,
    model_detail TEXT,
    evaluate_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
