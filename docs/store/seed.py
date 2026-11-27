"""تولید فایل پشتیبان نمونهٔ آسوده (.asudeh) و مخاطب‌ها برای اسکرین‌شات‌های فروشگاه."""
import json
import os
import subprocess
import sys
import time

NOW = int(time.time() * 1000)
MIN = 60_000
HOUR = 60 * MIN
DAY = 24 * HOUR


def at(days_ago: int, hour: int, minute: int) -> int:
    """محاسبهٔ زمان بر پایهٔ امروز ساعت مشخص (تقریبی بر حسب ساعت محلی)."""
    base = NOW - (NOW % DAY) - (3 * HOUR + 30 * MIN)  # نیمه‌شب تهران
    return base - days_ago * DAY + hour * HOUR + minute * MIN


CONTACTS = [
    ("مریم کریمی", "09123456789"),
    ("علی رضایی", "09359876543"),
    ("سارا محمدی", "09192223344"),
    ("پدرام احمدی", "09127778899"),
]

HEADER = {
    "format": "asudeh-backup",
    "version": 2,
    "createdAt": NOW,
    "appVersion": "1.0.0-beta1",
    "settings": {
        "language": "FA",
        "theme": "LIGHT",
        "date_style": "AUTO",
        "persian_digits": "true",
        "show_message_clock": "true",
        "compact_list": "false",
        "one_line_preview": "false",
    },
    "rules": [
        {"address": "9990", "kind": "ALLOW", "createdAt": NOW - 5 * DAY},
        {"address": "50009911", "kind": "BLOCK", "createdAt": NOW - 3 * DAY},
    ],
    "keywordRules": [
        {"keyword": "وام فوری", "kind": "BLOCK", "createdAt": NOW - 4 * DAY},
    ],
    "groupNames": [],
    "senderPatterns": [
        {"pattern": "500099*", "kind": "BLOCK", "createdAt": NOW - 2 * DAY},
    ],
    "quickReplies": [
        "الان در جلسه هستم، بعداً تماس می‌گیرم.",
        "رسیدم، خبر می‌دهم.",
    ],
}

MESSAGES = [
    # گفتگوی شخصی با مریم کریمی (امروز و دیروز — همراه شماره کارت برای نمایش تراشهٔ کپی)
    {
        "address": "09123456789",
        "body": "سلام مریم جان، فردا ساعت ۱۰ جلسه با تیم طراحی داریم، اسلایدها آماده شد؟",
        "date": at(1, 17, 15),
        "dateSent": at(1, 17, 15),
        "type": 2,
        "read": True,
        "folder": "INBOX",
    },
    {
        "address": "09123456789",
        "body": "سلام، بله فایل نهایی آماده است. هزینهٔ چاپ جزوه‌ها هم ۲۴۰ هزار تومان شد.",
        "date": at(1, 17, 22),
        "dateSent": at(1, 17, 22),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },
    {
        "address": "09123456789",
        "body": "شماره کارت بفرست همین الان انتقال بدهم.",
        "date": at(0, 9, 40),
        "dateSent": at(0, 9, 40),
        "type": 2,
        "read": True,
        "folder": "INBOX",
    },
    {
        "address": "09123456789",
        "body": "ممنون؛ شماره کارت: 6037997100001230 به نام مریم کریمی",
        "date": at(0, 9, 43),
        "dateSent": at(0, 9, 43),
        "type": 1,
        "read": True,
        "folder": "INBOX",
        "starred": True,
    },
    {
        "address": "09123456789",
        "body": "انجام شد، رسیدش را برایت می‌فرستم.",
        "date": at(0, 9, 48),
        "dateSent": at(0, 9, 48),
        "type": 2,
        "read": True,
        "folder": "INBOX",
    },

    # بانک ملی (تراکنش واقعی بانکی در صندوق)
    {
        "address": "200011",
        "body": "بانک ملی ایران\nانتقال وجه: 2,400,000- ریال\nحساب: 0105***842\nمانده: 48,320,000 ریال\n1405/09/06 09:47",
        "date": at(0, 9, 47),
        "dateSent": at(0, 9, 47),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },
    {
        "address": "200011",
        "body": "بانک ملی ایران\nواریز: 15,000,000+ ریال\nحساب: 0105***842\nمانده: 50,720,000 ریال\n1405/09/05 14:10",
        "date": at(1, 14, 10),
        "dateSent": at(1, 14, 10),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },

    # رمز یکبار مصرف
    {
        "address": "200011",
        "body": "مشتری گرامی بانک ملی\nرمز پویا: 749218\nمبلغ: 2,400,000 ریال\nاعتبار: ۲ دقیقه",
        "date": at(0, 9, 46),
        "dateSent": at(0, 9, 46),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },
    {
        "address": "Digikala",
        "body": "کد ورود شما به دیجی‌کالا: 583921\nاین کد را در اختیار دیگران قرار ندهید.",
        "date": at(0, 9, 15),
        "dateSent": at(0, 9, 15),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },

    # گفتگوی شخصی دیگر (علی رضایی)
    {
        "address": "09359876543",
        "body": "سلام، گزارش نسخهٔ جدید آماده شد. ساعت ۱۶ تماس بگیریم؟",
        "date": at(0, 8, 50),
        "dateSent": at(0, 8, 50),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },
    {
        "address": "09359876543",
        "body": "حتماً، ساعت ۱۶ خوبه.",
        "date": at(0, 8, 55),
        "dateSent": at(0, 8, 55),
        "type": 2,
        "read": True,
        "folder": "INBOX",
    },

    # پیامک خدماتی (پست ایران)
    {
        "address": "200030",
        "body": "مرسوله پستی شما با کد رهگیری 149203847120 به واحد توزیع تحویل شد.",
        "date": at(1, 11, 30),
        "dateSent": at(1, 11, 30),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },

    # پیامک سارا محمدی
    {
        "address": "09192223344",
        "body": "لینک مقالهٔ طراحی که گفته بودم: https://asudehapp.ir",
        "date": at(2, 19, 5),
        "dateSent": at(2, 19, 5),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },

    # پدرام احمدی و همراه اول برای پر بودن فهرست صندوق
    {
        "address": "09127778899",
        "body": "سلام، فردا صبح ساعت ۹ دفتر هستی؟",
        "date": at(2, 11, 20),
        "dateSent": at(2, 11, 20),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },
    {
        "address": "9990",
        "body": "مشترک گرامی همراه اول، بسته اینترنت ۳۰ روزه برای شما فعال شد.",
        "date": at(3, 16, 40),
        "dateSent": at(3, 16, 40),
        "type": 1,
        "read": True,
        "folder": "INBOX",
    },

    # تبلیغات (پوشهٔ تبلیغات)
    {
        "address": "500040123",
        "body": "فروش ویژه پاییزه! تا ۵۰٪ تخفیف پوشاک و کیف و کفش؛ همین حالا از سایت ما خرید کنید. لغو ۱۱",
        "date": at(0, 9, 30),
        "dateSent": at(0, 9, 30),
        "type": 1,
        "read": False,
        "folder": "PROMO",
    },
    {
        "address": "90001420",
        "body": "وام فوری بدون ضامن تا ۲۰۰ میلیون تومان با سود کم! ثبت‌نام آنلاین همین حالا. لغو ۱۱",
        "date": at(0, 8, 40),
        "dateSent": at(0, 8, 40),
        "type": 1,
        "read": False,
        "folder": "PROMO",
    },
    {
        "address": "30008811",
        "body": "تخفیف ۷۰ درصدی اشتراک ویژه فیلم و سریال، فرصت محدود خرید اقساطی! لغو ۱۱",
        "date": at(1, 16, 20),
        "dateSent": at(1, 16, 20),
        "type": 1,
        "read": True,
        "folder": "PROMO",
    },
    {
        "address": "50002299",
        "body": "پیشنهاد شگفت‌انگیز خرید گوشی اقساطی بدون پیش‌پرداخت با ارسال رایگان. لغو ۱۱",
        "date": at(1, 12, 10),
        "dateSent": at(1, 12, 10),
        "type": 1,
        "read": True,
        "folder": "PROMO",
    },
    {
        "address": "10004455",
        "body": "مشاوره رایگان سرمایه‌گذاری و بورس، عضویت در کانال ویژه تخفیف‌ها! لغو ۱۱",
        "date": at(2, 15, 0),
        "dateSent": at(2, 15, 0),
        "type": 1,
        "read": True,
        "folder": "PROMO",
    },

    # کلاهبرداری / فیشینگ (پوشهٔ کلاهبرداری با جعل دامنه و سرشماره)
    {
        "address": "09120009988",
        "body": "ابلاغیه جدید سامانه ثنا برای شما ثبت شد. جهت مشاهده و پیگیری فوری روی لینک زیر کلیک کنید:\nhttp://adl1ran.ir/view",
        "date": at(0, 9, 20),
        "dateSent": at(0, 9, 20),
        "type": 1,
        "read": False,
        "folder": "SCAM",
    },
    {
        "address": "09390004455",
        "body": "مشتری گرامی بانک ملی! حساب شما مسدود شده است. برای رفع مسدودی وارد لینک شوید:\nhttp://bm1.ir/unlock",
        "date": at(1, 18, 45),
        "dateSent": at(1, 18, 45),
        "type": 1,
        "read": True,
        "folder": "SCAM",
    },
]


def write_backup(path: str) -> None:
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(HEADER, ensure_ascii=False) + "\n")
        for msg in MESSAGES:
            row = {
                "kind": "sms",
                "dateSent": msg.get("dateSent", msg["date"]),
                "subId": -1,
                "starred": False,
                **msg,
            }
            f.write(json.dumps(row, ensure_ascii=False) + "\n")


def seed_contacts(emu: str) -> None:
    adb = "/home/khoshi/Android/Sdk/platform-tools/adb"
    existing = subprocess.check_output(
        [adb, "-s", emu, "shell", "content", "query", "--uri", "content://com.android.contacts/data",
         "--projection", "data1"],
        text=True,
    )
    for name, phone in CONTACTS:
        if phone in existing:
            continue
        subprocess.check_call([
            adb, "-s", emu, "shell",
            "content insert --uri content://com.android.contacts/raw_contacts --bind dirty:i:0",
        ])
        q = subprocess.check_output(
            [adb, "-s", emu, "shell",
             "content query --uri content://com.android.contacts/raw_contacts --projection _id --sort '_id DESC'"],
            text=True,
        )
        import re
        m = re.search(r"_id=(\d+)", q)
        if not m:
            raise RuntimeError(f"Could not parse raw_contact_id from: {q!r}")
        raw_id = m.group(1)
        subprocess.check_call([
            adb, "-s", emu, "shell",
            f"content insert --uri content://com.android.contacts/data "
            f"--bind raw_contact_id:i:{raw_id} "
            f"--bind mimetype:s:vnd.android.cursor.item/name "
            f"--bind \"data1:s:{name}\"",
        ])
        subprocess.check_call([
            adb, "-s", emu, "shell",
            f"content insert --uri content://com.android.contacts/data "
            f"--bind raw_contact_id:i:{raw_id} "
            f"--bind mimetype:s:vnd.android.cursor.item/phone_v2 "
            f"--bind data1:s:{phone} --bind data2:i:2",
        ])


if __name__ == "__main__":
    out_file = os.path.join(os.path.dirname(os.path.abspath(__file__)), "asudeh-demo.asudeh")
    write_backup(out_file)
    print(f"Wrote {out_file} ({len(MESSAGES)} messages)")
    if len(sys.argv) > 1 and sys.argv[1] == "--push":
        emu = sys.argv[2] if len(sys.argv) > 2 else "emulator-5554"
        adb = "/home/khoshi/Android/Sdk/platform-tools/adb"
        subprocess.check_call([adb, "-s", emu, "push", out_file, "/sdcard/Download/asudeh-demo.asudeh"])
        seed_contacts(emu)
        print(f"Pushed backup and seeded contacts on {emu}")
