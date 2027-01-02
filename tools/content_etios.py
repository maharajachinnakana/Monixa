# Source of packs/etios-gd.json. Run: python3 tools/content_etios.py
# Rule: only numbers confirmed from Toyota Bharat spec page / toyota-club 1ND-TV FAQ are written as facts.
# Everything else is general car knowledge, and numbers that differ per car say "owner's manual-la check pannunga".
import json, os
L = []
def lesson(id, title, kw, body, quiz): L.append({"id": id, "title": title, "keywords": kw, "body": body.strip("\n"), "quiz": quiz})
def q(question, options, answer, why): return {"q": question, "options": options, "answer": answer, "why": why}

lesson("overview", "Etios GD — overview and key specs", ["etios", "gd", "specs", "overview", "specification", "1364", "d-4d"], """
Toyota Etios GD = diesel variant (1.4 D-4D). Toyota Bharat spec page-padi:

• Engine: 4 cylinder, 8 valve, SOHC, D-4D, 1364 cc
• Power: 68 PS (50 kW) @ 3800 rpm
• Torque: 170 Nm @ 1800–2400 rpm
• Fuel system: Common Rail Direct Injection (CRDI)
• Gearbox: 5-speed manual, front-wheel drive
• Fuel tank: 45 litres
• Tyres: 185/60 R15
• Brakes: front ventilated disc, rear drum
• Suspension: front MacPherson strut, rear torsion beam
• Size: 4265 x 1695 x 1510 mm, wheelbase 2550 mm, boot 595 L (sedan)

Engine family code: 1ND-TV (Toyota "ND" diesel).

Note: Unga 2012 car-oda exact variant / service details-kku owner's manual + Toyota service book final authority.

Adutha lessons-la ovvoru system-a (engine, fuel, cooling, brakes...) step-by-step paakalam. 'next' sollunga.
""", [
    q("Etios GD engine displacement?", ["1364 cc", "1197 cc", "1496 cc", "1998 cc"], 0, "1.4 D-4D = 1364 cc."),
    q("Etios GD-la rear brakes?", ["Drum", "Ventilated disc", "Solid disc", "Air brake"], 0, "Front ventilated disc, rear drum."),
    q("Peak torque range?", ["1800–2400 rpm", "5000–6000 rpm", "800–1000 rpm", "3800 rpm only"], 0, "170 Nm @ 1800-2400 rpm."),
])

lesson("diesel-cycle", "How a diesel engine works (4-stroke)", ["diesel", "four stroke", "4 stroke", "compression ignition", "cycle", "how engine works"], """
Diesel engine-la petrol maari spark plug illa. Compression-la gaali romba soodaagi, diesel inject pannina thaanaga eriyum = compression ignition.

4 strokes (piston mela-keela 4 dhadava = 2 crankshaft turns):
1. Intake — piston keela pogum, clean air ullae varum (diesel illa, air mattum).
2. Compression — piston mela vandhu air-a romba adhigama nerukkum; air soodaagum. (Diesel-la compression ratio petrol-ah vida jaasthi.)
3. Power — top-la diesel fine spray-a inject aagum, eri, piston-a keela thalludhu. Idhu thaan velai.
4. Exhaust — piston mela pogum, eriyina gas exhaust valve vazhiya veliya pogum.

Etios 4 cylinders — ovvoru cylinder-um vera vera nerathula power stroke kudukkum, adhanaala engine smooth.

Petrol vs diesel: diesel-la torque jaasthi (low rpm-la pull), fuel efficiency nalla; but injection system precise-a irukkanum (adhanaala clean diesel mukkiyam).
""", [
    q("Diesel engine-la fuel eppadi eriyum?", ["Compression-la soodaana air-la thaanaga", "Spark plug-aala", "Battery spark-aala", "Glow plug mattum-aala"], 0, "Compression ignition."),
    q("Power stroke eppo nadakkum?", ["Fuel inject aagi eri piston-a keela thalludhu", "Piston keela pogum pothu air ullae varum", "Exhaust gas veliya pogum pothu", "Engine off pothu"], 0, "3rd stroke = power."),
])

lesson("engine-parts", "Engine mechanical parts", ["engine block", "head", "piston", "crankshaft", "camshaft", "timing chain", "head gasket", "valves", "connecting rod"], """
Engine-oda mukkiya parts (top to bottom):

• Cylinder head — valves, camshaft, injectors irukkum. Mela mudi maari.
• Head gasket — block + head-ku naduvula seal. Idhu poanaal coolant / oil / compression leak aagum (engine overheat, white smoke).
• Cylinder block — 4 cylinders kondadhu, main body.
• Piston + piston rings — compression-a seal pannum, oil control pannum.
• Connecting rod — piston-a crankshaft-oda inaikkum.
• Crankshaft — mela-keela motion-a suzhalchi motion-a maathum.
• Camshaft — valves-a open/close pannum. Etios 1ND-TV: SOHC, ovvoru cylinder-kum 2 valves (total 8).
• Timing chain — crankshaft-um camshaft-um sync-la vechirukkum. 1ND-TV-la roller chain (belt illa) — adhanaala belt maathura velai illa, aana chain sound / slack check pannanum.
• Oil pan (sump) — keela engine oil store.
• Flywheel — clutch-kku inaippu, engine smooth-a suzhala.

Important: timing sync poiduchuna valves-um pistons-um mothalaam — DIY pannaadheenga, workshop-la pannunga.
""", [
    q("Head gasket fail aana enna aagalam?", ["Coolant / oil / compression leak", "Tyre pressure kuraiyum", "Horn work aagaadhu", "AC gas theernjudum"], 0, "Head and block naduvula seal."),
    q("1ND-TV timing drive?", ["Roller chain", "Rubber belt", "Gear only", "Shaft"], 0, "Toyota-club 1ND-TV FAQ: roller chain."),
    q("Etios GD total valves?", ["8", "12", "16", "4"], 0, "4 cylinders x 2 valves."),
])

lesson("fuel-system", "Fuel system (common rail)", ["fuel", "common rail", "crdi", "injector", "filter", "high pressure pump", "water separator", "diesel filter", "rail"], """
Diesel tank (45 L) -> filter -> pump -> rail -> injectors.

1. Fuel tank — 45 litres (Toyota spec). Low fuel-ku odadheenga; tank keela-la irukkura paadhai/soil pump-a pathikkum.
2. Fuel filter (with water separator) — soil and water-a pidikkum. Water separator drain pannaama vittaal pump / injectors haalaagum. Filter maatra interval owner's manual-la check pannunga.
3. Low-pressure + high-pressure pump — 1ND-TV engine family-la Bosch CP3 type high pressure pump (toyota-club FAQ). Idhu diesel-a romba adhigama pressure-kku uyarthum.
4. Common rail — oru pipe; ella injectors-kkum same high pressure diesel store.
5. Injectors — ECU sollum pothu electronic-a open aagi romba chinna spray thallum. Pilot + main + post injection nu pala dhadava.
6. ECU — sensors (rail pressure, air flow, coolant temp, RPM) paathu quantity + timing decide pannum.

Symptoms of fuel problems: hard start, jerk, smoke, power kuraivu, rough idle.
Caution: Common rail system high pressure — engine odum pothu fuel lines-a thodaadheenga / loosen pannaadheenga. Injector work = workshop.

Tip: Nalla pump-la diesel podunga; thappaana diesel / thanni = injectors-kku seri-seyya mudiyaadha damage.
""", [
    q("Diesel-la water separator yen mukkiyam?", ["Thanni injectors/pump-a damage pannum", "Mileage kootum", "Battery charge pannum", "AC-kaaga"], 0, "Water lubrication illa, corrosion undaakkum."),
    q("Common rail na enna?", ["Ella injectors-kkum high pressure fuel store pannura pipe", "Tyre rail", "Oil cooler", "Clutch part"], 0, "Shared high-pressure fuel accumulator."),
    q("Etios tank capacity?", ["45 litres", "35 litres", "55 litres", "60 litres"], 0, "Toyota spec: 45 L."),
])

lesson("air-turbo-egr", "Air intake, turbo and EGR", ["turbo", "turbocharger", "egr", "air filter", "intake", "intercooler", "boost", "smoke"], """
Diesel-ku kedaikkura air-a adhigam pannanum; adhu thaan turbo-vin velai.

• Air filter — soil-a nikkum. Adhu adaichuttaa power kuraiyum, karuppu pugai varum. Vaazhkaila oru dhadava clean/replace check pannunga.
• Turbocharger — exhaust gas oru turbine-a suzhalum; adhu innoru fan-a suzhatti air-a ullae adhigama thalludhu (boost). Athigama air = athigama fuel eriyum = power. Toyota-club-padi Etios-kaana 1ND-TV version-la fixed-geometry turbo.
• Turbo-kku oil venum: oil illaama / ketta oil-la odina turbo seekiram poidum. Gaali thamizha high-speed drive-kku piragu konjam neram idle-la vidalam (modern engines-la romba avasiyam illa, aana gentle-a start/stop nalladhu).
• EGR valve — konjam exhaust gas-a thirumbi intake-kku anuppum; combustion temperature kuraikkum (NOx kuraikka). Aana carbon soot serum — EGR/intake adaikkalam (toyota-club: EGR carbon build-up common).

Symptoms: whistle (turbo), power drop, thick black smoke, rough idle (EGR carbon), limp mode.
Clean intake + EGR periodically — workshop-la.
""", [
    q("Turbo enna pannum?", ["Athigama air-a engine-kku thallum", "Fuel-a thanneer aakkum", "Tyre pressure paakkum", "Clutch-a control pannum"], 0, "Boost = compressed air."),
    q("EGR valve-oda velai?", ["Konjam exhaust gas-a intake-kku thirumba anuppurathu", "Coolant-a cool pannuradhu", "Brake assist", "Oil filter"], 0, "Combustion temp kuraiyum."),
])

lesson("cooling", "Cooling system", ["cooling", "radiator", "coolant", "thermostat", "water pump", "overheat", "fan", "temperature"], """
Combustion-la vara heat-la konja paguthi thaan velai; micham heat-a remove pannanum.

Flow: water pump -> engine block/head (heat-a eduthukkum) -> thermostat -> radiator (gaalai-la cool) -> thirumba pump.

• Coolant = thanni + antifreeze mixture. Overheat-um, freeze-um, corrosion-um thadukkum.
• Thermostat — engine thanda irukkum pothu close (seekiram warm-up). Soodaanaa open. Toyota-club-padi 1ND-TV thermostat mechanical, ~80–84 C range.
• Water pump — coolant-a suzhatchi kondu pogum.
• Radiator + cooling fan — gaalai / fan-a cool pannum.
• Reservoir (expansion) tank — coolant level paarka.

Rules:
1. Engine soodaa irukkum pothu radiator cap THIRAKKAADHEENGA — steam/hot coolant-la katti. 
2. Coolant level cold engine-la mattum paarunga (MIN–MAX).
3. Coolant type + mix ratio — owner's manual-la check pannunga.
4. Temperature gauge mela pona, safe-ah oththi nillunga, engine off pannunga.

Coolant kuraiyaaradhu = leak (hose, radiator, water pump, head gasket) check.
""", [
    q("Soodaana engine-la radiator cap thirakkalaama?", ["Illa, aabathu (hot steam/coolant)", "Aamaa, seekiram", "Fan odum pothu mattum", "Coolant kuraivaa irundha mattum"], 0, "Pressurised hot coolant."),
    q("Thermostat velai?", ["Coolant flow-a temperature-padi control pannum", "Fuel filter", "Lights", "Steering"], 0, "Cold-la close, hot-la open."),
])

lesson("lubrication", "Lubrication — engine oil and filter", ["oil", "engine oil", "oil filter", "lubrication", "oil pressure", "service", "sump", "viscosity"], """
Engine oil-oda 4 velai: lubricate (urasal kuraikka), cool, clean (soot-a eduthukka), seal.

Path: oil pan -> oil pump -> oil filter -> main bearings, piston cooling, camshaft, turbo -> thirumba pan.

• Oil filter — metal thuzhigal, soot-a filter pannum. Oil maathum pothu filter-um maathanum.
• Oil pressure light (red, can-picture) eriyuthu = udane vandi nirutthi engine off. Idhu romba serious.
• Diesel-la soot adhigam; adhanaala diesel-kku seri-aana grade oil use pannanum (API CJ-4 / ACEA-type specs — ungal manual-la solliyirukkum).
• Oil grade, quantity, change interval — **owner's manual + Toyota service book-la check pannunga** (naan vera number sollala, thappaa sollakoodaadhu).
• Toyota-club-padi: late post-injection (particulate system-kaaga) oil-la diesel kalakkalaam — adhanaala oil-a time-ku maathunga; oil level adhigamaa pona (diesel kalanthu irukkalam) workshop-la paarunga.
• Oil consumption: konjam irukkalam; oru 1000 km-kku 0.3 L varai normal nu oru Toyota TSB (1ND-TV) sollum — adhukku mela paakkanum.

Dipstick check: flat place, engine off, 5 nimisham kazhichu, thutti, MIN-MAX.
""", [
    q("Oil pressure red light eriyudhu. Enna pannanum?", ["Udane nirutthi engine off, workshop", "Continue driving", "Tyre pressure paaru", "AC off"], 0, "Bearing damage risk."),
    q("Oil grade / quantity number enga confirm pannanum?", ["Owner's manual + service book", "Yaaraavadhu sonna number", "Guess", "Internet forum mattum"], 0, "Variant-kku maarum."),
])

lesson("electrical", "Electrical — battery, alternator, starter, glow plugs", ["battery", "alternator", "starter", "glow plug", "electrical", "fuse", "not starting", "dead battery"], """
• Battery (12 V) — engine start-kku power. Off-la irukkum pothu lights, ECU-kku.
• Alternator — engine oda pothu battery-a charge pannum, car electricals-a odakkum. Belt-la suzhalum (serpentine belt).
• Starter motor — battery current-la flywheel-a suzhatti engine-a start pannum.
• Glow plugs (diesel) — cold-la combustion chamber-a pre-heat pannum, cold start easy. Dashboard-la coil symbol = glow indicator. 
• ECU + sensors — rpm, temperature, rail pressure...
• Fuses / relays — box-la; shorting paathukaakka.

Common problems:
1. "Click click" — battery weak / terminals loose.
2. Engine suzhalum aana start aagala — fuel, glow plugs, rail pressure.
3. Battery light on while driving — alternator / belt.

Safety: Battery terminals-a thodum pothu negative (–) first remove, last connect. Jump-start pannum pothu cables order owner's manual-la paarunga.

Battery size / Ah rating — manual-la paarunga.
""", [
    q("Diesel cold start-kku help pannura part?", ["Glow plugs", "Spark plugs", "Air filter", "Muffler"], 0, "Pre-heat."),
    q("Battery disconnect pannum pothu entha terminal first?", ["Negative (–)", "Positive (+)", "Rendum ore time", "Onnum paakka venaam"], 0, "Short-circuit risk kuraiyum."),
])

lesson("clutch-gearbox", "Clutch and gearbox (5-speed manual)", ["clutch", "gearbox", "gear", "transmission", "pressure plate", "flywheel", "release bearing", "clutch plate", "manual"], """
Engine continuous-a suzhalum; wheels stop aaganum. Adhai connect/disconnect panra thaan clutch.

Clutch parts:
• Flywheel — engine-oda inaindhu suzhalum.
• Clutch plate (disc) — friction material, gearbox input shaft-oda.
• Pressure plate — plate-a flywheel-kku press pannum (spring).
• Release bearing — pedal thalli pothu pressure-a release pannum.
• Clutch pedal + (hydraulic) cylinders — pedal force-a bearing-kku anuppum.

Pedal mithichaa: plate + flywheel separate -> engine-um gearbox-um disconnect -> gear maatra easy. Pedal vidaa: connect.

Gearbox (5-speed): gear pairs vera vera ratio; 1st = more torque slow; 5th = overdrive-like, fuel economy. Reverse-um irukku. Gear oil gearbox-kkulla; type/quantity/interval -> manual.

Habits: 
1. Clutch pedal mela kaalai vechu (riding) odadheenga — plate seekiram poidum.
2. Traffic light-la gear-la nikkaama neutral + handbrake.
3. Slip = rpm yerum, speed yeraadhu -> clutch plate worn.
4. Hard gear = clutch drag / low gear oil / cable/hydraulic issue.

Clutch plate maathurathu workshop velai (gearbox kazhattanum).
""", [
    q("Clutch slip-oda symptom?", ["RPM yerum aana speed yeraadhu", "Brake sound", "Horn kammi", "AC cool aagaadhu"], 0, "Plate worn."),
    q("Clutch pedal mela kaal vechu odinaa?", ["Plate seekiram worn aagum", "Mileage kootum", "Nothing", "Battery charge aagum"], 0, "Partial slip -> heat."),
])

lesson("drivetrain", "Drivetrain: FWD, driveshafts, CV joints, differential", ["drive shaft", "cv joint", "differential", "axle", "fwd", "front wheel drive", "boot", "wheel drive"], """
Etios front-wheel drive (FWD): engine + gearbox munnaadi, munnaadi wheels-ku power.

• Gearbox + differential ore unit (transaxle). Differential — corner-la ulla wheel + veliya wheel vera vera speed-la suzhala udhavum.
• Driveshafts (half shafts) — differential-la irundhu wheels-kku.
• CV joints — driveshaft-oda rendu end-la; steering thiruppum pothum suspension mela-keela pogum pothum power thara.
• CV boot — rubber cover, grease-a hold pannum. Kizhinjaa grease veliya poi, soil ulle poi joint seekiram poidum.

Symptom: vandiya full lock-la thiruppum pothu "tak tak tak" — CV joint worn. 
Check: rubber boot kizhinju, grease thuli thuli-aa irukka nu paarunga. Kizhinja udane maathunga; boot mattum maathina joint thappikkum.
""", [
    q("Steering full thiruppum pothu 'tak tak' sound?", ["CV joint worn", "Battery", "Air filter", "Fuel pump"], 0, "Outer CV joint typical."),
    q("Etios entha wheels-kku power thara?", ["Front wheels", "Rear wheels", "All four", "Illa"], 0, "Front-wheel drive."),
])

lesson("suspension-steering", "Suspension and steering", ["suspension", "shock absorber", "macpherson", "torsion beam", "steering", "rack", "bush", "stabiliser", "alignment", "power steering", "strut"], """
Suspension road bumps-a absorb pannum; tyre road-a pidichirukka.

Etios (Toyota spec): front MacPherson strut, rear torsion beam.
• Coil spring — vandiyai thaangum. 
• Shock absorber / strut — spring bounce-a adakkum. Oil leak / bounce = maatra.
• Strut mount + bearing — strut-oda mela; thiruppum pothu/bumps-la "kat" sound.
• Lower arm + rubber bushes — wheel-a position-la vechirukkum; bush kizhinja clunk.
• Stabiliser (anti-roll) bar + links — corner-la lean kuraikkum; link clunk common.
• Rear torsion beam — rendu rear wheels-a oru beam-la inaikkum; simple, strong.

Steering: steering wheel -> steering column -> rack and pinion -> tie rods -> wheels. Power assist (hydraulic illa electric) variant-padi; unga car-la entha type nu manual / workshop-la confirm pannunga.

Wheel alignment (toe, camber): tyre wear / vandi pull-a fix pannum. Gaddi gundu-la gadi vizhundha piragu check pannunga.
Symptoms: bumps-la clunk = bush/links; vandi oru pakkam pulls = alignment / tyre pressure; steering vibration = wheel balance.
""", [
    q("Etios rear suspension type?", ["Torsion beam", "MacPherson strut", "Air suspension", "Double wishbone"], 0, "Toyota spec."),
    q("Bumps-la 'clunk' sound-ku common kaaranam?", ["Worn bushes / stabiliser links", "Air filter", "Battery", "Fuel"], 0, "Rubber / link joints."),
])

lesson("brakes", "Brakes", ["brake", "brakes", "disc", "drum", "pads", "shoes", "master cylinder", "brake fluid", "abs", "booster"], """
Brake = movement energy-a heat-a maathi vandi-a nirutthum.

Pedal -> brake booster (vacuum assist) -> master cylinder -> brake fluid pressure -> wheel cylinders/calipers.

Etios: front ventilated disc, rear drum (Toyota spec).
• Disc brake: pad-a rotor (disc) mela press pannum caliper. Ventilated = rendu layer naduvula gaali — nalla cooling.
• Drum brake: drum ullae brake shoes veliya thalli drum-a pidikkum. Handbrake-um rear-la.
• Brake fluid — hygroscopic (thanni eerikkum); maatra interval + grade (DOT type) manual-la paarunga.
• ABS variant-ah illaya — unga car-la confirm pannunga (variant-padi).

Warning signs:
1. Squeal / grinding -> pads worn -> udane maathunga (disc-a kedukkum).
2. Pedal soft / floor-ku pogudhu -> air / leak / fluid — DRIVE PANNAADHEENGA, workshop-ku tow.
3. Pull to one side -> stuck caliper / uneven wear.
4. Vibration while braking -> warped disc.

Brake pads maatra, fluid maatra -> safety work, quality parts use pannunga.
""", [
    q("Brake pedal floor-ku pogudhu. Enna seyya?", ["Drive pannaama workshop (tow)", "Continue", "Horn adi", "AC on"], 0, "Brake failure risk."),
    q("Ventilated disc-oda benefit?", ["Nalla cooling", "Light aagum", "Silence", "Fuel kammi"], 0, "Naduvula air gap."),
    q("Etios rear brake (spec)?", ["Drum", "Ventilated disc", "Carbon ceramic", "None"], 0, "Toyota spec page."),
])

lesson("tyres-wheels", "Tyres and wheels", ["tyre", "tire", "wheel", "pressure", "rotation", "balancing", "185/60", "alignment", "tread"], """
Etios tyre size (Toyota spec): 185/60 R15.
Padikkum murai: 185 = width mm, 60 = sidewall height = width-oda 60%, R = radial, 15 = rim inch.

• Tyre pressure: driver door pillar sticker / owner's manual-la paarunga (load-padi maarum). Mahinaa oru dhadava, cold tyres-la check.
• Under-inflated = mileage kuraivu, sidewall heat, handling mosam. Over-inflated = centre wear, grip kuraivu.
• Tread depth: wear bar (tyre groove-la small bar) level-a vandhaa maathunga (legal minimum 1.6 mm commonly).
• Rotation (5,000–10,000 km typical suggestion) + balancing + alignment -> even wear.
• Spare tyre-yum pressure check.
• Date code (DOT 4 digits = week/year) — 5–6 years mela pazhaiya tyres-a replace consider.

Nut tighten: cross pattern-la, torque wrench-oda — manual spec.

Puncture -> flat level-la, handbrake, jack points manual-la, wheel chocks.
""", [
    q("185/60 R15 — 15 enna?", ["Rim diameter (inch)", "Width", "Speed", "Weight"], 0, "15 inch rim."),
    q("Tyre pressure check eppadi?", ["Cold tyres-la, sticker value-padi", "Odina udane", "Eppadiyum", "Oru varusham ku onnu"], 0, "Heat pressure-a kootum."),
])

lesson("maintenance", "Basic maintenance checklist", ["maintenance", "service", "checklist", "weekly check", "routine", "schedule"], """
Interval numbers (km/months) Toyota service book-la irukku — naan ingu number kudukkala, athu thaan final.

Weekly / before long drive:
1. Engine oil level (dipstick, flat place, cold).
2. Coolant level (reservoir MIN–MAX, cold).
3. Brake fluid level.
4. Washer fluid.
5. Tyre pressure (spare-um) + cracks / nails.
6. Lights, indicators, horn, wipers.
7. Under the car — leak spots (oil, coolant, fuel).
8. Dashboard warning lights start pannum pothu ellaam off aagudhanu.

Service-la pothuvaa nadappadhu:
• Engine oil + oil filter
• Air filter check / clean
• Fuel filter + water separator drain/replace (diesel)
• Brake pads / shoes, fluid
• Belts, hoses, battery, suspension, steering play
• Tyre rotation, alignment if needed

Service record vechukkunga — resale-kkum nalladhu.
""", [
    q("Weekly check-la entha level cold engine-la paakkanum?", ["Coolant", "AC gas", "Speed", "Radio"], 0, "Hot coolant dangerous + reading wrong."),
    q("Diesel car-la service-la special filter?", ["Fuel filter + water separator", "Spark plug", "Catalyst", "Petrol pump"], 0, "Water in diesel kills injectors."),
])

lesson("common-issues", "Common 1ND-TV diesel issues", ["problem", "issue", "not starting", "smoke", "jerk", "noise", "loss of power", "check engine", "injector", "fault"], """
Toyota-club 1ND-TV FAQ + unga-kku theriyara pothuvaana issues (ellaa vandikkum varum nu illa):

1. EGR + intake carbon build-up -> rough idle, power drop, smoke. Periodic cleaning (workshop).
2. Injector / fuel pressure problems -> hard start, jerk, black smoke. Injector replace panna ECU-la correction code program pannanum (solenoid type).
3. Fuel rail pressure regulator clog/wear -> power loss.
4. Oil dilution from late post-injection -> oil level rise; oil-a time-ku maathunga.
5. Early head-gasket failures in some engines -> coolant loss, white smoke.
6. Turbo whistle / loss of boost -> intake hose crack, turbo wear.
7. Glow plug difficult removal (DIY pannaadheenga).

Symptom -> idea:
• Hard start cold -> glow plugs, battery, fuel.
• Black smoke -> air-fuel imbalance: air filter, injectors, EGR, turbo.
• White smoke (constant) -> coolant entering (head gasket) / unburnt fuel.
• Blue smoke -> oil burning.
• Power kuraivu -> air filter, fuel filter, boost leak, EGR.

OBD scanner (Bluetooth ELM327) vachu fault codes padikkalam — code = clue, confirm-a illa; workshop-la conform pannunga.
""", [
    q("Constant white smoke oru possible kaaranam?", ["Coolant entering cylinder (head gasket)", "Low tyre", "Weak horn", "Dirty wiper"], 0, "Coolant steam."),
    q("Fault code (OBD) enna?", ["Clue; confirm pannanum", "Final answer", "Warranty", "Fuel price"], 0, "Code tells which system; cause verify pannanum."),
])

lesson("warning-lights", "Dashboard warning lights and safety", ["warning light", "dashboard", "check engine", "oil light", "battery light", "temperature light", "safety", "abs light"], """
Red = udane nirutthu. Yellow/Amber = seekiram check.

RED:
• Oil pressure (oil can) -> udane off, udhavi.
• Coolant temperature (thermometer) -> oththi, off, cool aana piragu check.
• Brake warning -> brake fluid / handbrake / system issue.
• Battery/charging -> alternator / belt.
• Seat belt, door open.

AMBER:
• Check engine (engine icon) -> ECU fault; solid = paarkanum, blinking = severe.
• ABS -> ABS system (normal brakes work, ABS illa).
• Glow plug (coil) -> start pannum pothu on, off aana piragu start (diesel). Driving-la on/flash = glow system / engine fault.
• Low fuel, airbag (if fitted).

Safety basics:
1. Engine odum pothu bonnet kizha kai vekkaadheenga (fan, belt).
2. Jack-mela nikkum vandiya keela poi velai seyyaadheenga — jack stand use pannunga.
3. Closed garage-la engine odavittu velai seyyaadheenga (exhaust gas).
4. Fuel leak -> engine off, flame illa.
5. Vandiyin icons-oda exact meaning: owner's manual.

Breakdown: hazard lights, safe side, reflective triangle, help.
""", [
    q("Red oil-can light driving-la eriyuthu. Action?", ["Udane safe-a nirutthi engine off", "Continue", "Radio on", "Speed kootu"], 0, "Lubrication loss -> engine damage."),
    q("Jack-mela nikkum vandi-keela velai?", ["Jack stand illa-na seyyakoodaadhu", "Fine", "Quick-a seyyalam", "Ok if small"], 0, "Jack slip aagalam."),
])

lesson("driving-tips", "Driving and mileage tips for diesel", ["mileage", "driving", "tips", "fuel economy", "turbo care", "economy", "efficiency"], """
1. Smooth accelerate / brake — mileage-kku biggest help.
2. Engine torque 1800–2400 rpm-la peak (spec) — adhukku ulle shift pannina pull nalla, fuel-um save.
3. Lugging (romba low rpm-la high gear) — engine-kku kashtam; down-shift.
4. Tyre pressure correct + load kuraiva.
5. AC: highway-la windows-up + AC nalladhu; city-la slow traffic-la AC load-a kootum.
6. Cold start-la udane rev pannaadheenga; konjam neram smooth-a odunga. Long drive piragu sudden engine-off-kku pathil konjam neram gentle driving + 30 sec idle (turbo care).
7. Nalla diesel, trusted pump.
8. Long idling waste.
9. Regular service — dirty filters = mileage drop.

Mileage figure (kmpl) driving + road-padi maarum; naan number sollala — fuel fill-to-fill method-la unga car-oda real number calculate pannalam: km / litres.
""", [
    q("Real mileage calculate panra murai?", ["Fill-to-fill: km / litres", "Dashboard mattum", "Guess", "Catalogue"], 0, "Tank full-to-full accurate."),
    q("Lugging na enna?", ["Romba low rpm-la high gear-la odudal", "Fast driving", "Idle", "Reverse"], 0, "Engine-kku stress."),
])

pack = {"type": "teach", "id": "etios-gd", "title": "Toyota Etios GD (diesel)", "topic": "etios", "version": 1, "lessons": L}
if __name__ == "__main__":
    for les in L:
        for qq in les["quiz"]:
            assert 0 <= qq["answer"] < len(qq["options"]) and len(qq["options"]) >= 2
    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "packs", "etios-gd.json")
    json.dump(pack, open(out, "w"), ensure_ascii=False, indent=1)
    print("ok", len(L), "lessons")
