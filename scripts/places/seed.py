# Turns the Overpass snapshots into V7__places.sql. Usage: python3 -I seed.py <raw dir> <output.sql>
import json, sys, re, os
raw, out = sys.argv[1], sys.argv[2]
BASES = {'shillong': 'shillong', 'cherrapunji': 'cherrapunji', 'dawki': 'dawki'}
SKIP = re.compile(r'school|college|hospital|\bbank\b|\batm\b|office|petrol|police station|defunct|closed|parking|toilet', re.I)

def category(t):
    if t.get('amenity') in ('restaurant', 'cafe'): return t['amenity'].upper()
    if t.get('waterway') == 'waterfall' or re.search(r'\b(falls|waterfall)\b', t.get('name:en', t.get('name', '')), re.I): return 'WATERFALL'
    if t.get('natural') == 'beach': return 'BEACH'
    if t.get('tourism') == 'zoo' or re.search(r'sanctuary|wildlife|national park|tiger reserve', t.get('name', ''), re.I): return 'WILDLIFE'
    if t.get('tourism') in ('museum', 'gallery'): return 'MUSEUM'
    if t.get('amenity') == 'place_of_worship': return 'SPIRITUAL'
    if t.get('tourism') == 'viewpoint': return 'VIEWPOINT'
    if t.get('historic'): return 'HERITAGE'
    if t.get('leisure') in ('park', 'garden'): return 'PARK'
    return 'NATURE' if t.get('natural') or t.get('leisure') == 'nature_reserve' else 'HERITAGE' if re.search(r'fort|palace|temple|church|mosque|mahal', t.get('name', ''), re.I) else 'PARK'

def score(t, cat):
    s = 1 + (4 if 'wikidata' in t else 0) + (2 if 'wikipedia' in t else 0)
    s += {'WATERFALL': 3, 'BEACH': 3, 'VIEWPOINT': 1, 'MUSEUM': 1}.get(cat, 0)
    s += 1 if t.get('tourism') == 'attraction' else 0
    return s + (1 if 'website' in t or 'opening_hours' in t else 0)

q = lambda v: 'null' if v is None else "'" + v.replace("'", "''") + "'"
rows, seen_ids, counts = [], set(), {}
for file in sorted(os.listdir(raw)):
    if not file.endswith('.json'): continue
    slug = file[:-5]
    best = {}
    for e in json.load(open(os.path.join(raw, file))):
        t = e['tags']
        name = (t.get('name:en') or t['name']).strip()
        point = e if 'lat' in e else e.get('center')
        if not point or len(name) < 3 or len(name) > 90 or not re.search('[A-Za-z]', name): continue
        if SKIP.search(name) or name.lower() == slug or 'place' in t or re.search(r'university$', name, re.I) or SKIP.search(t.get('opening_hours', '')) or t.get('access') in ('private', 'no'): continue
        cat = category(t)
        kind = 'FOOD' if cat in ('RESTAURANT', 'CAFE') else 'SIGHT'
        item = (score(t, cat), f"osm:{e['type']}/{e['id']}", kind, cat, name, point['lat'], point['lon'], t)
        key = (kind, name.lower())
        if key not in best or item[0] > best[key][0]: best[key] = item
    for kind, cap in (('SIGHT', 120), ('FOOD', 60)):
        chosen = sorted((i for i in best.values() if i[2] == kind), key=lambda i: (-i[0], i[1]))[:cap]
        for s, pid, k, cat, name, lat, lon, t in chosen:
            if pid in seen_ids: continue
            seen_ids.add(pid)
            fee = t.get('charge')
            free = 'true' if t.get('fee') == 'no' else 'false'
            hours = t.get('opening_hours')
            cuisine = t.get('cuisine') if kind == 'FOOD' else None
            rows.append(f"({q(pid)}, {q(slug)}, {q(k)}, {q(cat)}, {q(name)}, {lat:.5f}, {lon:.5f}, {q(hours[:200] if hours else None)}, {q(fee[:100] if fee else None)}, {free}, {q(cuisine[:100] if cuisine else None)}, {s}, '2026-12-14')")
            counts.setdefault(slug, [0, 0])[0 if k == 'SIGHT' else 1] += 1
sql = '''-- Snapshot of OpenStreetMap, © OpenStreetMap contributors, Open Database Licence (ODbL) 1.0.
-- Community data: opening hours and fees have not been verified.
create table places (
    id               text primary key,
    destination_slug text not null references destinations (slug),
    kind             text not null check (kind in ('SIGHT', 'FOOD')),
    category         text not null,
    name             text not null,
    latitude         numeric(8, 5) not null,
    longitude        numeric(8, 5) not null,
    opening_hours    text,
    listed_fee       text,
    free             boolean not null,
    cuisine          text,
    score            integer not null,
    retrieved_on     date not null
);

create index places_destination on places (destination_slug);
'''
for i in range(0, len(rows), 500):
    sql += '\ninsert into places values\n' + ',\n'.join(rows[i:i+500]) + ';\n'
open(out, 'w').write(sql)
print(len(rows), 'places'); [print(f'  {k}: {v[0]} sights, {v[1]} food') for k, v in counts.items()]
