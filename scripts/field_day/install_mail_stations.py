"""Install the mail and snow stations in a closed Minecraft 26.1.2 Open Yard save."""
import argparse
import gzip
import json
import re
import struct
import uuid
from pathlib import Path


WORLD = "Frenchie Field Day - Open Yard"
SOURCE = Path(__file__).with_name("stations")
BOX_POS = (23, 64, 8)


def string(value):
    raw = value.encode("ascii")
    return struct.pack(">H", len(raw)) + raw


def field(kind, name, payload):
    return bytes([kind]) + string(name) + payload


def ints(values):
    return struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values)


def words(identity):
    return struct.unpack(">4i", identity.bytes)


def array(identity):
    return "[I;" + ",".join(map(str, words(identity))) + "]"


def address_record(owner, name, box):
    location = field(11, "pos", ints(BOX_POS)) + field(8, "dimension", string("minecraft:overworld")) + b"\0"
    return (field(11, "owner", ints(words(owner))) + field(8, "name", string(name))
            + field(10, "location", location) + field(11, "id", ints(words(box))) + b"\0")


def register(file, owner, name, box):
    # Match the exact SavedData codec used by MailboxDirectory.Address. Insert at the
    # front of its compound list so other addresses and unknown saved fields survive.
    record = address_record(owner, name, box)
    key = field(9, "addresses", b"")
    if file.exists():
        raw = gzip.decompress(file.read_bytes())
        if record in raw:
            return
        if field(11, "owner", ints(words(owner))) in raw:
            raise ValueError("This owner already has a registered mailbox; leave that address intact.")
        if raw.count(key) != 1:
            raise ValueError("Unrecognized mailbox directory; left it intact.")
        offset = raw.index(key) + len(key)
        kind, size = struct.unpack_from(">Bi", raw, offset)
        if not (kind == 10 or (kind == 0 and size == 0)) or size < 0:
            raise ValueError("Unrecognized address list; left it intact.")
        raw = raw[:offset] + struct.pack(">Bi", 10, size + 1) + record + raw[offset + 5:]
    else:
        addresses = key + struct.pack(">Bi", 10, 1) + record
        raw = field(10, "", field(10, "data", addresses + b"\0") + field(3, "DataVersion", struct.pack(">i", 4790)) + b"\0")
    file.parent.mkdir(parents=True, exist_ok=True)
    temp = file.with_suffix(".pending")
    temp.write_bytes(gzip.compress(raw, mtime=0))
    temp.replace(file)


def install(world, owner_name, owner_uuid):
    if not re.fullmatch(r"[A-Za-z0-9_]{1,16}", owner_name):
        raise ValueError("Use the player's Minecraft username.")
    pack_data = world / "datapacks" / WORLD / "data"
    if not (pack_data / "fieldday/function/home.mcfunction").is_file():
        raise ValueError("Open Yard datapack missing.")
    if not owner_uuid:
        players = list((world / "players/data").glob("*.dat"))
        if len(players) != 1:
            raise ValueError("Supply --owner-uuid to select the recipient.")
        owner_uuid = uuid.UUID(players[0].stem)
    mailbox = uuid.uuid5(owner_uuid, "fieldday-open-yard-mailbox-v1")
    load_tag = pack_data / "minecraft/tags/function/load.json"
    tag = json.loads(load_tag.read_text(encoding="utf8")) if load_tag.exists() else {"values": []}
    if "fieldday:load_stations_once" not in tag["values"]:
        tag["values"].append("fieldday:load_stations_once")
    register(world / "data/frenchies/mailboxes.dat", owner_uuid, owner_name, mailbox)
    for source in SOURCE.iterdir():
        destination = pack_data / "fieldday" / ("predicate" if source.suffix == ".json" else "function") / source.name
        if source.name == "load.mcfunction":
            destination = destination.with_name("load_stations_once.mcfunction")
        destination.parent.mkdir(parents=True, exist_ok=True)
        data = source.read_text(encoding="utf8").replace("OWNER_UUID", array(owner_uuid)).replace("BOX_UUID", array(mailbox))
        destination.write_text(data, encoding="utf8")
    load_tag.parent.mkdir(parents=True, exist_ok=True)
    load_tag.write_text(json.dumps(tag, indent=2) + "\n", encoding="utf8")
    print(f"Open Yard stations installed for {owner_name} ({owner_uuid}). Mailbox {mailbox} at {BOX_POS}.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world", type=Path)
    parser.add_argument("--owner-name", required=True)
    parser.add_argument("--owner-uuid", type=uuid.UUID)
    args = parser.parse_args()
    install(args.world, args.owner_name, args.owner_uuid)
