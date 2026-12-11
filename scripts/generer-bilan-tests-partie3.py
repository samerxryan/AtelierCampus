from pathlib import Path
import json, xml.etree.ElementTree as ET
from datetime import datetime, timezone
root=Path.cwd(); cases=[]
for f in sorted((root/'target/surefire-reports').glob('TEST-*.xml')):
    suite=ET.parse(f).getroot()
    for t in suite.findall('testcase'):
        bad=t.find('failure') is not None or t.find('error') is not None
        outcome='ÉCHEC' if t.find('failure') is not None else 'ERREUR' if t.find('error') is not None else 'IGNORÉ' if t.find('skipped') is not None else 'RÉUSSI'
        cases.append({'test':t.get('name',''),'classe':t.get('classname',''),'resultat':outcome})
failed=sum(x['resultat'] in ('ÉCHEC','ERREUR') for x in cases); skipped=sum(x['resultat']=='IGNORÉ' for x in cases)
out={'origine':'Rapports XML Maven Surefire générés par mvnw test','dateGeneration':datetime.now(timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ'),'total':len(cases),'reussis':len(cases)-failed-skipped,'echoues':failed,'ignores':skipped,'tests':cases}
(root/'src/main/resources/static/test-summary.json').write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(f'Tests: {len(cases)}; réussis: {out["reussis"]}; échecs: {failed}; ignorés: {skipped}')
