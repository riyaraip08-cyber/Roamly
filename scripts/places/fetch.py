# Downloads OpenStreetMap places into the current directory. Run from an empty folder, then seed.py.
# A refresh must become a new migration; never edit one that has been applied.
import json, subprocess, time, re, os
root=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..')
sql=open(os.path.join(root,'backend/src/main/resources/db/migration/V3__destinations.sql')).read()
dest={}
for line in sql.split('\n'):
    if line.startswith("('"):
        slug=line[2:line.index("'",2)]
        m=re.search(r', ([\d.]+), ([\d.]+)\)[,;]$',line)
        if m: dest[slug]=(float(m[1]),float(m[2]))
dest['dawki']=(25.1906,92.0231)  # search centre only, not shown
radius={'goa':50000,'coorg':45000,'wayanad':40000,'meghalaya':0,'hampi':12000,'alleppey':15000,'varkala':10000}
def run(q):
    for attempt in range(14):
        url=['https://overpass.private.coffee/api/interpreter','https://overpass-api.de/api/interpreter'][attempt%2]
        r=subprocess.run(['curl','-sS','-m','180','-A','Roamly-dev/0.1','--data-urlencode','data='+q,url],capture_output=True).stdout
        if r.lstrip().startswith(b'{'): return json.loads(r)['elements']
        print('  retry',r[:100].replace(b'\n',b' ')); time.sleep(20)
    raise SystemExit('overpass gave up')
for slug,(lat,lon) in dest.items():
    R=radius.get(slug,18000)
    if not R or os.path.exists(slug+'.json'): continue
    a=f'(around:{R},{lat},{lon})'
    q=f'''[out:json][timeout:150];
(nwr{a}["name"]["tourism"~"^(attraction|viewpoint|museum|gallery|zoo|theme_park)$"];
 nwr{a}["name"]["historic"]["wikidata"];
 nwr{a}["name"]["waterway"="waterfall"];
 nwr{a}["name"]["natural"~"^(beach|cave_entrance)$"];
 nwr{a}["name"]["amenity"="place_of_worship"]["wikidata"];
 nwr{a}["name"]["leisure"~"^(park|nature_reserve|garden)$"]["wikidata"];
);out center tags 600;
nwr{a}["name"]["amenity"~"^(restaurant|cafe)$"]["cuisine"];out center tags 150;'''
    els=run(q)
    json.dump(els,open(slug+'.json','w'))
    food=sum(1 for e in els if e['tags'].get('amenity') in('restaurant','cafe'))
    print(slug,'attractions',len(els)-food,'food',food,flush=True)
    time.sleep(8)
