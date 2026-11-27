#!/usr/bin/env python3
"""
Mock data generator for procurement and payment risk control system.
Generates SQL INSERT statements compatible with H2 database.
Output: data.sql in the same directory.
"""

import random
import os
from datetime import date, timedelta

random.seed(42)

# ============================================================
# Configuration
# ============================================================
BASE_DIR = os.path.dirname(os.path.abspath(__file__))
OUTPUT_FILE = os.path.join(BASE_DIR, "data.sql")

TODAY = date(2026, 7, 13)
START_DATE = date(2026, 1, 1)
END_DATE = date(2026, 7, 10)

# ============================================================
# Helper functions
# ============================================================
def esc(s):
    """Escape single quotes for SQL."""
    if s is None:
        return "NULL"
    return "'" + str(s).replace("'", "''") + "'"

def date_sql(d):
    """Format a date for SQL."""
    if d is None:
        return "NULL"
    return "'" + d.strftime("%Y-%m-%d") + "'"

def dec(v):
    """Format a decimal for SQL."""
    if v is None:
        return "NULL"
    return f"{v:.2f}"

def rand_date(start, end):
    """Return a random date between start and end."""
    delta = (end - start).days
    return start + timedelta(days=random.randint(0, delta))

def rand_phone():
    """Generate a random Chinese mobile phone number."""
    prefixes = ["138", "139", "150", "151", "152", "158", "159", "186", "187", "188", "136", "137", "155", "156", "185", "189"]
    prefix = random.choice(prefixes)
    suffix = ''.join([str(random.randint(0, 9)) for _ in range(8)])
    return prefix + suffix

def rand_bank_account():
    """Generate a random bank account number."""
    return ''.join([str(random.randint(0, 9)) for _ in range(16)])

def write_header(f, table_name):
    f.write(f"\n-- ============================================================\n")
    f.write(f"-- {table_name}\n")
    f.write(f"-- ============================================================\n")

# ============================================================
# 1. Department (10 rows)
# ============================================================
departments = [
    (1, "采购部", None, "陈总管"),
    (2, "财务部", None, "李明远"),
    (3, "审计部", None, "王审之"),
    (4, "技术部", None, "张工"),
    (5, "行政部", None, "赵行政"),
    (6, "市场部", None, "刘市场"),
    (7, "销售部", None, "孙销冠"),
    (8, "仓库管理部", None, "周仓管"),
    (9, "生产部", None, "吴厂长"),
    (10, "质检部", None, "郑质检"),
]

# ============================================================
# 2. Employee (50 rows)
# ============================================================
# (id, name, dept_id, position, phone, hire_date)
employee_names_pool = [
    # 采购部 (dept 1) - 8 employees, key risk roles
    ("张伟", 1, "采购经理", "2019-03-15"),
    ("李娜", 1, "高级采购专员", "2019-07-20"),
    ("王强", 1, "采购专员", "2020-01-10"),
    ("赵丽", 1, "采购专员", "2020-05-18"),
    ("刘洋", 1, "采购助理", "2021-03-01"),
    ("陈静", 1, "采购专员", "2021-08-12"),
    ("周涛", 1, "采购专员", "2022-02-14"),
    ("吴芳", 1, "采购助理", "2022-09-01"),
    # 财务部 (dept 2) - 8 employees, key risk roles
    ("孙鹏", 2, "财务总监", "2018-06-01"),
    ("马丽", 2, "财务经理", "2019-01-15"),
    ("黄强", 2, "会计主管", "2019-09-20"),
    ("林小红", 2, "出纳", "2020-04-10"),
    ("朱建", 2, "会计", "2020-11-05"),
    ("杨柳", 2, "会计", "2021-02-28"),
    ("何伟", 2, "审计主管", "2021-07-15"),
    ("郭芳", 2, "出纳", "2022-05-10"),
    # 审计部 (dept 3) - 5 employees
    ("罗刚", 3, "审计经理", "2019-04-01"),
    ("梁敏", 3, "审计专员", "2020-01-05"),
    ("宋涛", 3, "审计专员", "2020-08-20"),
    ("唐燕", 3, "合规专员", "2021-05-15"),
    ("韩冰", 3, "内控专员", "2022-01-10"),
    # 技术部 (dept 4) - 8 employees
    ("冯工", 4, "技术总监", "2018-01-10"),
    ("褚工", 4, "系统架构师", "2018-09-15"),
    ("卫工", 4, "高级开发工程师", "2019-06-20"),
    ("蒋工", 4, "开发工程师", "2020-03-01"),
    ("沈工", 4, "开发工程师", "2020-10-15"),
    ("韩工", 4, "测试工程师", "2021-04-20"),
    ("杨工", 4, "运维工程师", "2021-11-01"),
    ("朱工", 4, "安全工程师", "2022-06-15"),
    # 行政部 (dept 5) - 5 employees
    ("尤静", 5, "行政经理", "2019-08-01"),
    ("许芳", 5, "人事专员", "2020-05-01"),
    ("何丽", 5, "行政专员", "2021-01-10"),
    ("吕鹏", 5, "IT管理员", "2021-09-20"),
    ("施敏", 5, "行政助理", "2022-04-15"),
    # 市场部 (dept 6) - 5 employees
    ("张峰", 6, "市场总监", "2019-02-01"),
    ("孔杰", 6, "市场经理", "2020-06-15"),
    ("曹华", 6, "品牌专员", "2021-03-10"),
    ("严磊", 6, "市场专员", "2021-12-01"),
    ("华敏", 6, "市场分析师", "2022-07-15"),
    # 销售部 (dept 7) - 5 employees
    ("金鑫", 7, "销售总监", "2018-11-01"),
    ("魏锋", 7, "区域经理", "2020-02-15"),
    ("陶明", 7, "大客户经理", "2020-12-01"),
    ("姜华", 7, "销售代表", "2021-08-10"),
    ("戚磊", 7, "销售代表", "2022-03-01"),
    # 仓库管理部 (dept 8) - 3 employees
    ("谢仓", 8, "仓库主管", "2020-07-01"),
    ("邹理", 8, "仓管员", "2021-06-15"),
    ("喻明", 8, "物流专员", "2022-08-01"),
    # 生产部 (dept 9) - 3 employees
    ("柏生", 9, "生产主管", "2019-11-01"),
    ("水富", 9, "生产班组长", "2020-09-15"),
    ("窦强", 9, "生产作业员", "2022-01-05"),
]

employees = []
for i, (name, dept_id, position, hire_str) in enumerate(employee_names_pool):
    emp_id = i + 1
    hire_date = date.fromisoformat(hire_str) if isinstance(hire_str, str) else hire_str
    phone = rand_phone()
    employees.append((emp_id, name, dept_id, position, phone, hire_date))

# ============================================================
# 3. Supplier (200 rows)
# ============================================================
supplier_categories = ["原材料供应商", "办公用品", "IT设备", "物流服务", "设备维护", "咨询服务"]
credit_levels = ["A", "B", "C", "D"]

# Supplier name components: first-part + second-part + suffix = many unique names
supplier_first_parts = [
    "鼎丰", "鑫茂", "华源", "瑞丰", "恒通", "通达", "兴隆", "盛达", "永盛", "宏达",
    "中远", "天威", "恒力", "国泰", "华润", "广源", "东升", "昌源", "广利", "汇丰",
    "金茂", "利源", "明达", "南华", "鹏程", "全盛", "荣盛", "顺达", "泰和", "万通",
    "新源", "裕丰", "长源", "正泰", "中盛", "富达", "嘉华", "锦源", "康盛", "龙腾",
    "博远", "创达", "德信", "丰源", "广和", "海联", "金诚", "凯越", "蓝海", "美达",
    "诺信", "派尔", "启明", "瑞达", "三和", "天元", "威盛", "希杰", "亚泰", "智联",
    "艾科", "百润", "诚泰", "大华", "恩泽", "飞达", "高科", "汉兴", "吉安", "康恒",
    "力源", "铭远", "普泰", "奇瑞", "融合", "赛维", "天诚", "维科", "欣旺", "益海",
]

supplier_second_parts = [
    "科技", "实业", "商贸", "贸易", "发展", "投资", "控股", "控股集团",
    "实业发展", "企业管理", "供应链", "新材料", "精密制造",
]

suffixes = ["有限公司", "股份有限公司", "有限责任公司", "集团有限公司"]

# Distribute categories: roughly in proportion
# Total normal suppliers = 190, distribute across 6 categories
cat_targets = {"原材料供应商": 55, "办公用品": 30, "IT设备": 30, "物流服务": 25, "设备维护": 25, "咨询服务": 25}

suppliers = []
supplier_id_counter = 1
used_names = set()

# Helper to generate normal supplier address
def gen_address(category):
    cities = ["北京市朝阳区", "上海市浦东新区", "深圳市南山区", "广州市天河区", "杭州市滨江区",
              "成都市高新区", "武汉市东湖高新区", "南京市建邺区", "西安市高新区", "重庆市渝北区"]
    streets = ["科技路", "工业大道", "金融街", "软件园路", "开发区路",
               "创业路", "中心路", "建设路", "人民路", "滨江路"]
    num = random.randint(1, 500)
    return f"{random.choice(cities)}{random.choice(streets)}{num}号"

def gen_unique_name():
    """Generate a unique supplier name."""
    while True:
        first = random.choice(supplier_first_parts)
        second = random.choice(supplier_second_parts)
        suffix = random.choice(suffixes)
        full_name = first + second + suffix
        if full_name not in used_names:
            used_names.add(full_name)
            return full_name

contact_persons_pool = ["张三", "李四", "王五", "赵六", "钱七", "孙八", "周九", "吴十",
                        "陈先生", "刘女士", "黄经理", "林总", "郑工", "魏主管", "江经理",
                        "王经理", "张总", "李工", "赵主管", "钱经理", "周总", "吴先生", "郑女士"]

# Generate 190 normal suppliers
for category in supplier_categories:
    target = cat_targets[category]
    for _ in range(target):
        full_name = gen_unique_name()
        credit = random.choices(credit_levels, weights=[5, 35, 45, 5])[0]
        reg_date = rand_date(date(2010, 1, 1), date(2025, 12, 31))
        address = gen_address(category)
        contact_person = random.choice(contact_persons_pool)
        contact_phone = rand_phone()
        bank_account = rand_bank_account()
        status = 0
        suppliers.append((supplier_id_counter, full_name, category, credit, reg_date, address,
                          contact_person, contact_phone, bank_account, status))
        supplier_id_counter += 1

# ---- RISK SUPPLIERS (IDs 191-200) ----
supplier_id_counter = 191

# 2 幽灵供应商 (191-192): register_date within last 30 days, vague address
ghost_data = [
    ("鑫茂贸易有限公司", "原材料供应商", "B", TODAY - timedelta(days=15),
     "深圳市某工业区", "王生", rand_phone(), rand_bank_account(), 0),
    ("鼎丰商贸有限公司", "办公用品", "B", TODAY - timedelta(days=8),
     "广州市某街道", "刘生", rand_phone(), rand_bank_account(), 0),
]
for name, cat, credit, reg_d, addr, cp, cph, ba, st in ghost_data:
    suppliers.append((supplier_id_counter, name, cat, credit, reg_d, addr, cp, cph, ba, st))
    supplier_id_counter += 1

# 3 高风险供应商 (193-195): credit_level='D', status=2 (观察中)
high_risk_data = [
    ("宏达实业有限公司", "原材料供应商", "D", rand_date(date(2015,1,1), date(2020,12,31)),
     "西安市高新区创业路88号", "赵六", rand_phone(), rand_bank_account(), 2),
    ("永盛集团有限公司", "IT设备", "D", rand_date(date(2015,1,1), date(2020,12,31)),
     "武汉市东湖高新区科技路156号", "钱七", rand_phone(), rand_bank_account(), 2),
    ("兴隆股份公司", "物流服务", "D", rand_date(date(2015,1,1), date(2020,12,31)),
     "成都市高新区工业大道200号", "孙八", rand_phone(), rand_bank_account(), 2),
]
for name, cat, credit, reg_d, addr, cp, cph, ba, st in high_risk_data:
    suppliers.append((supplier_id_counter, name, cat, credit, reg_d, addr, cp, cph, ba, st))
    supplier_id_counter += 1

# 3 黑名单供应商 (196-198): status=1 (黑名单), but still have orders
blacklist_data = [
    ("通达贸易有限公司", "原材料供应商", "C", rand_date(date(2012,1,1), date(2019,12,31)),
     "北京市朝阳区建设路123号", "周九", rand_phone(), rand_bank_account(), 1),
    ("广源实业有限公司", "设备维护", "C", rand_date(date(2012,1,1), date(2019,12,31)),
     "上海市浦东新区金融街88号", "吴十", rand_phone(), rand_bank_account(), 1),
    ("东升股份公司", "咨询服务", "C", rand_date(date(2012,1,1), date(2019,12,31)),
     "深圳市南山区创业路55号", "陈先生", rand_phone(), rand_bank_account(), 1),
]
for name, cat, credit, reg_d, addr, cp, cph, ba, st in blacklist_data:
    suppliers.append((supplier_id_counter, name, cat, credit, reg_d, addr, cp, cph, ba, st))
    supplier_id_counter += 1

# 2 关联供应商 (199-200): similar bank_account, same contact_phone
shared_phone = rand_phone()
affiliated_data = [
    ("嘉华贸易有限公司", "原材料供应商", "B", rand_date(date(2016,1,1), date(2020,12,31)),
     "杭州市滨江区科技路77号", "刘女士", shared_phone, "6228480012345678", 0),
    ("锦源商贸有限公司", "原材料供应商", "B", rand_date(date(2016,3,1), date(2020,12,31)),
     "杭州市滨江区科技路79号", "黄经理", shared_phone, "6228480012345679", 0),
]
for name, cat, credit, reg_d, addr, cp, cph, ba, st in affiliated_data:
    suppliers.append((supplier_id_counter, name, cat, credit, reg_d, addr, cp, cph, ba, st))
    supplier_id_counter += 1

# Ensure exactly 200 suppliers
assert len(suppliers) == 200, f"Expected 200 suppliers, got {len(suppliers)}"

# ============================================================
# 4. Purchase Order (500 rows) + risk injection
# ============================================================

# We'll build orders carefully.
# Categories for orders
order_categories = ["原材料", "办公用品", "IT设备", "物流服务", "设备维护", "咨询服务"]

# First, assign which orders are risky
# We need: 10 fake purchases, 10 duplicate payments, 10 price deviation, 20 collusion
# Some orders may belong to multiple risk categories — keep them separate for clarity
# Order IDs: 1-500

# Normal supplier IDs: 1-190
# Ghost suppliers: 191-192
# High-risk: 193-195
# Blacklist: 196-198
# Affiliated: 199-200

# Define order risk categories by order_id
fake_purchase_order_ids = list(range(1, 11))       # orders 1-10: ghost/blacklist suppliers, no receipt
dup_payment_order_ids = list(range(11, 21))        # orders 11-20: will have duplicate payments
price_deviation_order_ids = list(range(21, 31))    # orders 21-30: price 30-80% above category avg
collusion_order_ids = list(range(31, 51))          # orders 31-50: same employee+supplier, ~50000
normal_order_ids = list(range(51, 501))            # orders 51-500: normal

# We'll build orders in ID order
orders = []

# -- Fake purchase orders (1-10) --
# Point to ghost (191-192) or blacklist (196-198) suppliers
fake_supplier_opts = [191, 192, 196, 197, 198]
fake_employees = [3, 4, 5, 7]  # 采购部 employees (risk actors)
for oid in fake_purchase_order_ids:
    sid = fake_supplier_opts[(oid - 1) % len(fake_supplier_opts)]
    eid = random.choice(fake_employees)
    dept_id = 1
    amount = round(random.uniform(5000, 200000), 2)
    od = rand_date(START_DATE, END_DATE)
    desc_options = ["日常采购物资", "紧急采购物资", "季度采购计划", "年度框架采购",
                    "备品备件采购", "生产原材料采购", "临时追加采购"]
    category = random.choice(order_categories)
    orders.append((oid, f"PO-2026-{oid:04d}", sid, eid, dept_id, amount, od, "已审批",
                   random.choice(desc_options), category))

# -- Duplicate payment orders (11-20) --
dup_suppliers = random.sample(range(1, 191), 10)
dup_employees = random.choices([e[0] for e in employees], k=10)
for i, oid in enumerate(dup_payment_order_ids):
    sid = dup_suppliers[i]
    eid = dup_employees[i]
    dept_id = random.choice([1, 4, 5, 6, 9])
    amount = round(random.uniform(3000, 150000), 2)
    od = rand_date(START_DATE, END_DATE)
    category = random.choice(order_categories)
    orders.append((oid, f"PO-2026-{oid:04d}", sid, eid, dept_id, amount, od, "已审批",
                   f"常规采购-批次{oid}", category))

# -- Price deviation orders (21-30): raw materials, amount 30-80% higher --
# For "原材料" category, the average normal amount will be around 50000-80000
# We'll make these 30-80% higher, so roughly 100000-250000
base_raw_prices = {
    "原材料": 60000,
    "办公用品": 8000,
    "IT设备": 30000,
    "物流服务": 15000,
    "设备维护": 25000,
    "咨询服务": 50000,
}
for oid in price_deviation_order_ids:
    sid = random.choice(range(1, 191))
    eid = random.choice([e[0] for e in employees if e[2] == 1])  # 采购部
    dept_id = 1
    category = "原材料"
    base = base_raw_prices.get(category, 50000)
    multiplier = random.uniform(1.30, 1.80)
    amount = round(base * multiplier, 2)
    od = rand_date(START_DATE, END_DATE)
    orders.append((oid, f"PO-2026-{oid:04d}", sid, eid, dept_id, amount, od, "已审批",
                   f"原材料采购-批次{oid}", category))

# -- Collusion orders (31-50): 4 groups of 5 orders, same empl+suppl, amount ~49800 --
# Group 1: employee 3 + supplier 50  (5 orders)
# Group 2: employee 4 + supplier 51  (5 orders)
# Group 3: employee 7 + supplier 52  (5 orders)
# Group 4: employee 8 + supplier 53  (5 orders)
collusion_patterns = [
    (3, 50, 49800),
    (4, 51, 49750),
    (7, 52, 49600),
    (8, 53, 49500),
]
col_idx = 0
for oid in collusion_order_ids:
    eid, sid, base_amt = collusion_patterns[col_idx // 5]
    col_idx += 1
    dept_id = 1
    # Vary amount slightly: base +/- up to 200
    amount = base_amt + random.uniform(-200, 0)
    od = rand_date(START_DATE, END_DATE)
    category = random.choice(["原材料", "办公用品", "IT设备"])
    orders.append((oid, f"PO-2026-{oid:04d}", sid, eid, dept_id, round(amount, 2), od, "已审批",
                   f"小型采购-批次{oid}", category))

# -- Normal orders (51-500) --
for oid in normal_order_ids:
    sid = random.choice(range(1, 191))
    eid = random.choice([e[0] for e in employees])
    dept_id = random.choice([1, 2, 4, 5, 6, 7, 8, 9])
    category = random.choice(order_categories)
    base = base_raw_prices.get(category, 30000)
    # Normal variation: 0.5x to 1.5x the base
    amount = round(base * random.uniform(0.5, 3.0), 2)
    amount = max(1000, min(500000, amount))
    od = rand_date(START_DATE, END_DATE)
    status = random.choices(["已审批", "已完成", "已取消"], weights=[40, 55, 5])[0]
    desc_options = ["日常采购", "季度采购", "年度采购计划", "紧急采购",
                    "生产物资采购", "办公用品补充", "设备更新采购", "服务类采购"]
    orders.append((oid, f"PO-2026-{oid:04d}", sid, eid, dept_id, amount, od, status,
                   random.choice(desc_options), category))

assert len(orders) == 500, f"Expected 500 orders, got {len(orders)}"

# ============================================================
# 5. Receiving Notes (400 rows - fewer than orders)
# ============================================================
# Fake purchase orders (1-10) should have NO receiving note
# Also some other random orders should lack receiving notes
# Total: 500 orders, 400 receiving notes, 100 orders without receipt
# 10 fake purchases definitely no receipt, plus 90 other random ones

orders_with_receipt = set(range(11, 501))  # exclude orders 1-10

# Among orders 11-500, randomly select 400 to have receipt
receiving_order_ids = sorted(random.sample(list(orders_with_receipt), 400))

receiving_notes = []
for i, oid in enumerate(receiving_order_ids):
    rn_id = i + 1
    note_no = f"RN-2026-{rn_id:04d}"
    # Get the order to match amount
    order = orders[oid - 1]  # orders are 0-indexed in list, oid is 1-indexed
    order_amount = order[5]
    rd = rand_date(max(order[6], START_DATE), END_DATE)  # receive date after order date
    qty = round(random.uniform(1, 100), 2)
    rn_amount = round(order_amount * random.uniform(0.95, 1.05), 2)
    checker = random.choice(["谢仓", "邹理", "喻明", "张伟", "李娜", "王强"])
    receiving_notes.append((rn_id, note_no, oid, rd, qty, rn_amount, checker))

assert len(receiving_notes) == 400, f"Expected 400 receiving notes, got {len(receiving_notes)}"

# ============================================================
# 6. Invoices (450 rows)
# ============================================================
# Fake purchase orders (1-10): no invoice (ghost/blacklist orders)
# Some other orders also lack invoices
# Total: 450 invoices for 500 orders

orders_with_invoice = set(range(11, 501))
invoice_order_ids = sorted(random.sample(list(orders_with_invoice), 450))

TAX_RATE = 0.13  # 13% VAT

invoices = []
for i, oid in enumerate(invoice_order_ids):
    inv_id = i + 1
    inv_no = f"INV-2026-{inv_id:04d}"
    order = orders[oid - 1]
    order_amount = order[5]
    order_date = order[6]
    inv_date = rand_date(order_date, min(order_date + timedelta(days=30), END_DATE))
    inv_amount = round(order_amount * random.uniform(0.98, 1.02), 2)
    tax_amount = round(inv_amount * TAX_RATE, 2)
    status = random.choices(["已收到", "已验证", "已入账"], weights=[30, 50, 20])[0]
    invoices.append((inv_id, inv_no, oid, inv_date, inv_amount, tax_amount, status))

assert len(invoices) == 450, f"Expected 450 invoices, got {len(invoices)}"

# ============================================================
# 7. Payments (460 rows, 10 invoices get duplicate payments)
# ============================================================
# Normal: 1 payment per invoice = 450 payments
# Duplicates: 10 invoices (from dup_payment_order_ids 11-20) each get 2 payments = +10
# Total: 460 payments

dup_payment_invoice_ids = []
# Find the invoice IDs for the duplicate payment orders (11-20)
for inv in invoices:
    if inv[2] in dup_payment_order_ids:  # inv[2] is order_id
        dup_payment_invoice_ids.append(inv[0])  # inv[0] is invoice id

# We need exactly 10 invoices for duplicate payments
# If the 10 dup_payment orders all have invoices, we have 10
# If some don't (unlikely since we excluded 1-10, but just in case), pick random ones
if len(dup_payment_invoice_ids) < 10:
    extra_needed = 10 - len(dup_payment_invoice_ids)
    existing = set(dup_payment_invoice_ids)
    other_inv_ids = [inv[0] for inv in invoices if inv[0] not in existing]
    dup_payment_invoice_ids.extend(random.sample(other_inv_ids, extra_needed))

dup_payment_invoice_ids = dup_payment_invoice_ids[:10]

payments = []
payment_id = 1
pay_methods = ["银行转账", "银行转账", "银行转账", "银行转账", "银行转账", "现金支付", "承兑汇票", "电汇"]
approvers = ["李明远", "马丽", "黄强", "孙鹏", "林小红", "陈总管", "王审之"]

# Map order_id to invoice for building payment records
order_invoice_map = {}
for inv in invoices:
    oid = inv[2]  # order_id
    if oid not in order_invoice_map:
        order_invoice_map[oid] = []
    order_invoice_map[oid].append(inv)

for inv in invoices:
    inv_id = inv[0]
    inv_amount = inv[4]
    order_id = inv[2]
    order = orders[order_id - 1]
    order_date = order[6]
    inv_date = inv[3]

    pay_date = rand_date(max(inv_date, order_date), min(inv_date + timedelta(days=60), TODAY))
    pay_amount = round(inv_amount * random.uniform(0.97, 1.03), 2)
    pay_method = random.choice(pay_methods)
    approver = random.choice(approvers)

    payment_no = f"PAY-2026-{payment_id:04d}"
    payments.append((payment_id, payment_no, order_id, inv_id, pay_amount, pay_date, pay_method, approver))
    payment_id += 1

    # For duplicate payment invoices: add a second payment
    if inv_id in dup_payment_invoice_ids:
        second_pay_date = pay_date + timedelta(days=random.randint(3, 30))
        second_amount = round(pay_amount * random.uniform(0.95, 1.05), 2)
        second_method = random.choice(pay_methods)
        second_approver = random.choice(approvers)
        second_payment_no = f"PAY-2026-{payment_id:04d}"
        payments.append((payment_id, second_payment_no, order_id, inv_id, second_amount,
                         second_pay_date, second_method, second_approver))
        payment_id += 1

assert len(payments) == 460, f"Expected 460 payments, got {len(payments)}"

# ============================================================
# 8. Contracts (100 rows)
# ============================================================
contracts = []
for i in range(1, 101):
    ct_id = i
    ct_no = f"CT-2026-{ct_id:04d}"
    sid = random.choice(range(1, 201))
    amount = round(random.uniform(10000, 1000000), 2)
    sign_date = rand_date(date(2025, 6, 1), date(2026, 6, 30))
    expire_years = random.choice([1, 1.5, 2, 2.5, 3])
    expire_date = sign_date + timedelta(days=int(365 * expire_years))
    terms_options = [
        "货到验收合格后30日内付款",
        "预付30%，验收后支付70%",
        "月结60天，按实际验收数量结算",
        "预付50%，货到付50%",
        "按季度据实结算，质保金5%",
        "货到付款，质保期1年",
        "分批供货，分批结算",
        "框架协议，按订单结算",
    ]
    terms = random.choice(terms_options)
    contracts.append((ct_id, ct_no, sid, amount, sign_date, expire_date, terms))

# ============================================================
# Write SQL output
# ============================================================
with open(OUTPUT_FILE, "w", encoding="utf-8") as f:
    f.write("-- ============================================================\n")
    f.write("-- Mock Data for Procurement & Payment Risk Control System\n")
    f.write(f"-- Generated: {TODAY}\n")
    f.write("-- Seed: 42\n")
    f.write("-- RISK PATTERNS INJECTED:\n")
    f.write("--   2 Ghost suppliers (191-192): recent registration, vague address\n")
    f.write("--   3 High-risk suppliers (193-195): credit_level='D', status=2\n")
    f.write("--   3 Blacklist suppliers (196-198): status=1, still have orders\n")
    f.write("--   2 Affiliated suppliers (199-200): shared phone, similar bank accounts\n")
    f.write("--   10 Fake purchases (orders 1-10): ghost/blacklist suppliers, NO receiving note\n")
    f.write("--   10 Duplicate payments (orders 11-20): 2 payments per invoice\n")
    f.write("--   10 Price anomalies (orders 21-30): 30-80% above normal for raw materials\n")
    f.write("--   20 Collusion patterns (orders 31-50): same empl+suppl, amounts just under 50000\n")
    f.write("-- ============================================================\n\n")

    # Department
    write_header(f, "Department")
    for d in departments:
        f.write(f"INSERT INTO department (id, name, parent_id, manager) VALUES ({d[0]}, {esc(d[1])}, {esc(d[2])}, {esc(d[3])});\n")

    # Employee
    write_header(f, "Employee")
    for e in employees:
        f.write(f"INSERT INTO employee (id, name, dept_id, position, phone, hire_date) VALUES ({e[0]}, {esc(e[1])}, {e[2]}, {esc(e[3])}, {esc(e[4])}, {date_sql(e[5])});\n")

    # Supplier
    write_header(f, "Supplier")
    for s in suppliers:
        f.write(f"INSERT INTO supplier (id, name, category, credit_level, register_date, address, contact_person, contact_phone, bank_account, status) VALUES ({s[0]}, {esc(s[1])}, {esc(s[2])}, {esc(s[3])}, {date_sql(s[4])}, {esc(s[5])}, {esc(s[6])}, {esc(s[7])}, {esc(s[8])}, {s[9]});\n")

    # Purchase Order
    write_header(f, "Purchase Order")
    for o in orders:
        oid, order_no, sid, eid, dept_id, amount, od, status, desc, category = o
        f.write(f"INSERT INTO purchase_order (id, order_no, supplier_id, employee_id, dept_id, amount, order_date, status, description, category) VALUES ({oid}, {esc(order_no)}, {sid}, {eid}, {dept_id}, {dec(amount)}, {date_sql(od)}, {esc(status)}, {esc(desc)}, {esc(category)});\n")

    # Receiving Note
    write_header(f, "Receiving Note")
    for rn in receiving_notes:
        rn_id, note_no, oid, rd, qty, rn_amount, checker = rn
        f.write(f"INSERT INTO receiving_note (id, note_no, order_id, receive_date, quantity, amount, checker) VALUES ({rn_id}, {esc(note_no)}, {oid}, {date_sql(rd)}, {dec(qty)}, {dec(rn_amount)}, {esc(checker)});\n")

    # Invoice
    write_header(f, "Invoice")
    for inv in invoices:
        inv_id, inv_no, oid, inv_date, inv_amount, tax_amount, status = inv
        f.write(f"INSERT INTO invoice (id, invoice_no, order_id, invoice_date, amount, tax_amount, status) VALUES ({inv_id}, {esc(inv_no)}, {oid}, {date_sql(inv_date)}, {dec(inv_amount)}, {dec(tax_amount)}, {esc(status)});\n")

    # Payment
    write_header(f, "Payment")
    for p in payments:
        pid, pno, oid, inv_id, amount, pay_date, pay_method, approver = p
        f.write(f"INSERT INTO payment (id, payment_no, order_id, invoice_id, amount, pay_date, pay_method, approver) VALUES ({pid}, {esc(pno)}, {oid}, {inv_id}, {dec(amount)}, {date_sql(pay_date)}, {esc(pay_method)}, {esc(approver)});\n")

    # Contract
    write_header(f, "Contract")
    for c in contracts:
        cid, cno, sid, amount, sign_date, expire_date, terms = c
        f.write(f"INSERT INTO contract (id, contract_no, supplier_id, amount, sign_date, expire_date, terms) VALUES ({cid}, {esc(cno)}, {sid}, {dec(amount)}, {date_sql(sign_date)}, {date_sql(expire_date)}, {esc(terms)});\n")

    f.write("\n-- ============================================================\n")
    f.write("-- End of data generation\n")
    f.write("-- ============================================================\n")

print(f"Data generation complete!")
print(f"Output file: {OUTPUT_FILE}")
print(f"Statistics:")
print(f"  departments:     {len(departments)}")
print(f"  employees:       {len(employees)}")
print(f"  suppliers:       {len(suppliers)} (incl. 10 risk)")
print(f"  purchase_orders: {len(orders)} (incl. 50 risk)")
print(f"  receiving_notes: {len(receiving_notes)}")
print(f"  invoices:        {len(invoices)}")
print(f"  payments:        {len(payments)} (incl. 10 duplicates)")
print(f"  contracts:       {len(contracts)}")
print()
print("Risk patterns summary:")
print("  Ghost suppliers (191-192): 2 - recent registration, vague address")
print("  High-risk suppliers (193-195): 3 - credit_level=D, status=2")
print("  Blacklist suppliers (196-198): 3 - status=1, still have orders")
print("  Affiliated suppliers (199-200): 2 - shared phone, similar bank accounts")
print("  Fake purchases (orders 1-10): 10 - no receiving note")
print("  Duplicate payments (orders 11-20): 10 - 2 payments per invoice")
print("  Price anomalies (orders 21-30): 10 - 30-80% above normal")
print("  Collusion patterns (orders 31-50): 20 - same empl+suppl, ~50000 each")
