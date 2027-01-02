"""Offline preflight for release configuration and the downloaded public notice."""
import argparse
from html.parser import HTMLParser
import ipaddress
import os
from pathlib import Path
import re
from urllib.parse import urlsplit


def check_host(host):
    value = (host or "").lower().rstrip(".")
    reserved = ("example.com", "example.org", "example.net", "localhost", "invalid", "local", "example", "test")
    if "." not in value or any(value == item or value.endswith("." + item) for item in reserved):
        raise ValueError("Supply a public domain")
    if any(not re.fullmatch(r"[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?", part) for part in value.split(".")):
        raise ValueError("Invalid hostname")
    try:
        ipaddress.ip_address(value)
    except ValueError:
        if value.split(".")[-1].isdigit():
            raise ValueError("Use a DNS hostname")
        return
    raise ValueError("Use a public DNS hostname")


def check_settings(url, email):
    if not url.isascii() or any(ord(c) < 33 or c in '\\"' for c in url):
        raise ValueError("Invalid privacy policy URL")
    parsed = urlsplit(url)
    if (parsed.scheme != "https" or parsed.username is not None or parsed.port not in (None, 443)
            or "?" in url or "#" in url or parsed.path.lower().endswith(".pdf")):
        raise ValueError("Use the direct public HTTPS policy page")
    check_host(parsed.hostname)
    if not re.fullmatch(r"[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}", email):
        raise ValueError("Missing or malformed support email")
    user, domain = email.split("@")
    if user.startswith(".") or user.endswith(".") or ".." in user:
        raise ValueError("Malformed support email")
    check_host(domain)


class NoticeText(HTMLParser):
    def __init__(self):
        super().__init__()
        self.parts = []
        self.hidden = 0

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style", "head", "template"):
            self.hidden += 1

    def handle_endtag(self, tag):
        if tag in ("script", "style", "head", "template"):
            self.hidden = max(0, self.hidden - 1)

    def handle_data(self, data):
        if not self.hidden:
            self.parts.append(data)


def check_body(content, email):
    if not content or len(content) > 1048576 or content.lstrip().startswith(b"%PDF"):
        raise ValueError("Expected a public HTML or text policy")
    parser = NoticeText()
    parser.feed(content.decode("utf-8"))
    parser.close()
    body = " ".join(" ".join(parser.parts).casefold().split())
    if any(x in body for x in ("replace with your", "not yet effective", "pending owner approval", "before publishing", "draft updated")):
        raise ValueError("Remove unfinished policy placeholders")
    if "glascend" not in body or "privacy" not in body:
        raise ValueError("Policy must identify Glascend")
    if not re.search(r"(?<![\w.%+-])" + re.escape(email.casefold()) + r"(?![\w-]|\.[a-z0-9])", body):
        raise ValueError("Configured support email missing from policy text")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--notice", type=Path)
    args = parser.parse_args()
    email = os.environ.get("SUPPORT_EMAIL", "")
    try:
        check_settings(os.environ.get("PRIVACY_POLICY_URL", ""), email)
        if args.notice:
            check_body(args.notice.read_bytes(), email)
    except (OSError, ValueError) as exc:
        raise SystemExit(f"Store preflight failed. {exc}") from exc
    print("STORE_PREFLIGHT_OK")
