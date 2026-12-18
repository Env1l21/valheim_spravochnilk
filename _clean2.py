import json, re
def field(wt,fname):
    m=re.search(r'\|\s*'+re.escape(fname)+r'\s*=\s*(.*?)(?=\n\||\n\}\})', wt, flags=re.S|re.I)
    return (m.group(1).strip() if m else '')
for name in ['krigen','hexen']:
    d=json.load(open(name+'.json',encoding='utf-8-sig'))
    wt=d['parse']['wikitext']['*']
    info={}
    for k in ['ангНазвание','описание','тип','поведение','фракция','локация','дроп','урон0?','урон1?','урон2?','здоровье0?','здоровье1?','здоровье2?','уязвимость','нейтрально','сопротивление','повышенное сопротивление','иммунитет']:
        v=field(wt,k)
        if v: info[k]=v
    open(name+'_clean.json','w',encoding='utf-8').write(json.dumps(info,ensure_ascii=False,indent=2))
print('ok')
