#!/usr/bin/env python3
"""Generate the 81 unique v1.5.2 news/event/banner illustrations locally.

This script is optional project tooling. It uses an installed CUDA-capable
PyTorch and diffusers environment, downloads a public Stable Diffusion XL
Lightning checkpoint, and writes reviewable 1280x720 WebP assets to a staging
directory. Pass --out-dir frontend/public/images/demo only after visually
reviewing the staged results.
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path


BASE = "photorealistic editorial news photograph, natural available light, realistic textures, documentary composition, sharp subject, 16:9 wide frame"
AVOID = (
    "text, letters, words, numbers, captions, logo, brand mark, watermark, readable signage, "
    "license plate, insignia, emblem, illustration, painting, cartoon, CGI, low resolution, blur, "
    "warped anatomy, extra limbs, fused fingers, distorted hands, duplicate objects, duplicate hoop, "
    "duplicate barbell, dorsal fin, extra blades, garbled lettering"
)

PROMPTS: dict[str, str] = {
    # Non-published news covers
    "news-165.webp": "macro photograph of an unmarked 300 mm semiconductor wafer with a precise grid of iridescent silicon dies on a cleanroom stage",
    "news-166.webp": "large natural gas processing and storage facility at blue hour, spherical tanks, stainless pipelines and distant processing towers",
    "news-167.webp": "steel high-voltage electricity pylons and transmission lines crossing open countryside, late afternoon",
    "news-168.webp": "climate adaptation project in farm country, green fields beside a restored ecological drainage ditch and small wetlands",
    "news-169.webp": "bright robotics and intelligent manufacturing teaching laboratory, industrial robot arms and university students working on a production cell",
    "news-170.webp": "modern low-emission industrial plant with clean production buildings, efficient ducts and an area of green landscaping",
    "news-171.webp": "modern automated manufacturing workshop with enclosed CNC machines, conveyors and industrial robotic equipment",
    "news-172.webp": "cleanroom technician in a completely plain white hooded protective suit operating a wafer fabrication machine, blank suit chest, no logos, no labels, no writing",
    "news-173.webp": "wide distant view of a container port with rows of plain dark gantry cranes, stacked blank containers and a small distant cargo ship, no lettering, no logos",
    "news-174.webp": "group of white wind turbines along green mountain ridges under a partly cloudy sky",
    "news-175.webp": "heavy-lift space rocket lifting off at night above a coast, brilliant engine plume and launch pad lights",
    "news-176.webp": "modular crewed space station orbiting above the blue Earth, solar arrays extended, clean white hardware without markings",
    "news-177.webp": "Chinese school students in a bright aerospace science education hall beside a large completely blank orange-and-white rocket display, smooth unmarked surfaces, no writing",
    "news-178.webp": "high-angle view of a dense city under intense summer heat haze, close buildings, bright sun and weak air circulation",
    "news-179.webp": "close view of a plain outdoor emergency warning loudspeaker mounted high on a pole against an empty pale sky, no buildings, no road signs, no numbers or letters",
    "news-180.webp": "group of rural Chinese elders talking together in a tidy village courtyard, a community health worker nearby, warm daylight",
    "news-181.webp": "regional grain brands displayed as open baskets of rice wheat corn millet and beans plus simple unlabelled flour sacks",
    "news-182.webp": "arbitration hearing in progress, two representatives seated across a plain conference table speaking into microphones, neutral beige wall with abstract art, no portraits, signs or logos",
    "news-183.webp": "high-angle view of a large container port, stacked plain containers, quay cranes and a cargo ship alongside the dock",
    "news-184.webp": "young scientist using an optical microscope in a bright modern research laboratory, glassware nearby",
    "news-185.webp": "exterior of a large data center campus with clean cooling units, ventilation towers and landscaped service roads",
    "news-186.webp": "Chinese students wearing plain school uniforms walking out through a school gate at the end of the day, no signs or badges",
    "news-187.webp": "modern bright childcare center, smiling toddlers playing with wooden blocks while two caregivers supervise, soft natural light",
    "news-188.webp": "undisturbed protected forest stream flowing over mossy stones, dense green trees and clean water",
    "news-189.webp": "workers in gloves sorting recyclable materials on a clean modern sorting line, plain work clothes and unmarked bins",
    "news-190.webp": "combined clean-energy landscape with an onshore wind farm beside rows of photovoltaic panels in green hills",
    "news-191.webp": "rural Chinese village with solar panels fitted to house roofs and courtyard canopies, tidy lanes and farmland",
    "news-192.webp": "diverse international delegates seated around a round conference table in a modern meeting room, engaged in discussion, no flags",
    "news-193.webp": "community residents speaking at a public hearing in a neighborhood hall, a panel listening at the front, plain walls",
    "news-194.webp": "teenagers from different backgrounds at a cultural exchange workshop, learning crafts and music together in a bright hall",
    "news-195.webp": "aerial view of drought-resilient terraced farmland with improved irrigation channels and small water-saving ponds",
    "news-196.webp": "large steel smelting plant viewed from outside, blast furnace and coke infrastructure, workers in protective clothing in the foreground",
    "news-197.webp": "humanitarian relief warehouse stacked with plain cardboard boxes, bottled water and folded blankets, workers checking stock",
    "news-198.webp": "technician maintaining a large plain emergency diesel generator in a hospital utility room, cables and cooling pipes visible",
    "news-199.webp": "volunteers in plain vests handing bottled water and unmarked relief parcels to families at an aid distribution point",
    "news-200.webp": "young university researchers and a senior professor working together in a modern laboratory, scientific instruments around them",
    "news-201.webp": "academics reviewing printed research manuscripts around a table, pages angled away so text is not readable, pens and notes",
    "news-202.webp": "Yellow River canyon with steep ochre cliffs and a modern water-conservancy dam and sluice gates in the river",
    "news-203.webp": "doctor in a bright clinic reviewing a patient health record on a tablet, patient seated nearby, screen out of focus",
    "news-204.webp": "container ship sailing across open sea, simple dark hull with no lettering, stacked containers in plain colors, wide horizon",
    "news-205.webp": "small county town set among green mountains beside a winding river, modern homes, bridges and farmland, late afternoon",
    "news-206.webp": "public service administrators meeting in a modern municipal service center, staff discussing documents and workflow screens",
    "news-207.webp": "group of wind turbines beside a compact electrical substation with transformers and transmission lines, green hills",
    "news-208.webp": "large container vessel at sea seen from a nearby escort boat, blank hull and plain containers, overcast maritime light",
    "news-209.webp": "semiconductor equipment technician in cleanroom clothing servicing a large unmarked wafer-processing machine, no labels",
    "news-210.webp": "container terminal filled with plain containers and blue gantry cranes, an unmarked feeder ship along the quay",
    "news-211.webp": "legal aid consultation in a community center, lawyer listening to an older resident and taking notes at a simple table",
    "news-212.webp": "sleek white high-speed train crossing a long bridge over a broad river, generic unmarked train, green banks and distant hills",
    # Event covers
    "event-001.webp": "high-altitude satellite photograph of the Red Sea, Bab el-Mandeb strait and Gulf of Aden, natural earth colors, cloud-free",
    "event-002.webp": "extreme macro photograph of an exposed semiconductor die with microscopic circuits, deep blue and copper reflections",
    "event-003.webp": "offshore wind farm in shallow blue sea, rows of white turbines and one maintenance vessel, clear sky",
    "event-004.webp": "astronaut in a white spacesuit performing a spacewalk outside a modular orbital station above Earth",
    "event-005.webp": "large supercell thunderstorm dropping a tornado over flat open farmland, dramatic dark cloud structure",
    "event-006.webp": "golden wheat fields on layered mountain terraces with a small rural village and morning mist",
    "event-007.webp": "automated container terminal with driverless carriers, cranes and neatly stacked plain containers",
    "event-008.webp": "plain humanoid robot working beside a technician on an automotive production line in a modern factory",
    "event-009.webp": "community volunteers and residents building a small neighborhood flower garden and benches in a green courtyard",
    "event-010.webp": "clear alpine lake beside a small village and forested mountains, clean reflections and unspoiled ecology",
    "event-011.webp": "international meeting of delegates in a circular conference hall, engaged in discussion, plain walls and no flags",
    "event-012.webp": "Chinese neighborhood residents attending an open community meeting, several raising hands while officials listen",
    "event-013.webp": "modern high-speed railway station with a sweeping roof, taxi loop and passengers outside, no station name",
    "event-014.webp": "sustainable residential neighborhood with rooftop solar panels, community wind turbines and green courtyards",
    "event-015.webp": "white high-speed train traveling on an elevated urban railway with a modern city skyline behind, unmarked train",
    "event-016.webp": "Peking opera performer in an elaborate traditional costume and iconic stage makeup in mid-performance, dark stage",
    "event-017.webp": "archaeologist carefully cleaning a pottery vessel inside a rectangular excavation trench, tools and sifted soil nearby",
    "event-018.webp": "empty standard athletics stadium with a red running track, green field and covered spectator stands",
    "event-019.webp": "older adults exercising on outdoor community fitness equipment in a sunny neighborhood park",
    "event-020.webp": "large offshore wind turbine array rising from a calm sea under a pale blue sky",
    "event-021.webp": "families and residents in a damaged urban neighborhood receiving assistance, resilient community scene, respectful and non-graphic",
    "event-022.webp": "bright modern Chinese school classroom with engaged students, a teacher at the front and books on desks, no wall text",
    "event-023.webp": "clean modern public buildings and a library in a planned green city district with wide walkways and young trees",
    "event-024.webp": "doctor consulting an older patient through a large video screen in a tidy clinic, medical team visible on the call",
    "event-025.webp": "rows of enterprise server racks in a modern data center with a technician walking the aisle for inspection",
    # Homepage carousel covers
    "banner-001.webp": "distributed rooftop solar panels covering several modern apartment buildings, clean city neighborhood in morning light",
    "banner-002.webp": "fresh vegetables and fruit arranged in open market baskets at a lively farmers market, no labels or price signs",
    "banner-003.webp": "long freight train carrying plain shipping containers across an open landscape, generic locomotive without markings",
    "banner-004.webp": "sleek unmarked high-speed train crossing a modern city viaduct, skyline and green hills in the distance",
    "banner-005.webp": "wooden boardwalk winding through a lush wetland with reeds, water lilies and birds, soft morning light",
    "banner-006.webp": "expansive solar power station on flat agricultural land, long rows of photovoltaic panels toward the horizon",
    "banner-007.webp": "modern data center corridor with symmetrical rows of dark server racks and subtle blue indicator lights, no logos",
    "banner-008.webp": "modular space station in low Earth orbit with solar arrays and the curved blue Earth below, clean unmarked hardware",
}

# Existing published assets that failed the v1.5.2 content audit: visible
# flags/brands/bib numbers, unrelated subjects, or captions that did not match
# the headline.  These replace the old files one-for-one and remain unique.
EXTRA_PROMPTS: dict[str, str] = {
    "news-004.webp": "bright semiconductor research laboratory, engineers in white coats examining an unmarked silicon wafer and computer chip, no wall screens and no flags",
    "news-007.webp": "long China-Europe freight train of plain containers crossing a broad Eurasian landscape at sunrise, unmarked locomotive",
    "news-008.webp": "citrus harvest in a lush terraced mountain orchard, farmer picking oranges and visitors joining a rural orchard tour",
    "news-014.webp": "large multilateral roundtable meeting of diverse delegates in a modern neutral conference room, plain walls, no flags, no emblems",
    "news-016.webp": "semiconductor cleanroom technicians inspecting a plain unmarked wafer beside yellow-light lithography equipment, no labels or case lettering",
    "news-019.webp": "modular Chinese-style crewed space station orbiting Earth with extended solar arrays, clean white hardware without flags or markings",
    "news-021.webp": "doctor in a humanitarian field clinic using a tablet to consult an older patient, medical tents and solar panels outside, respectful realistic scene",
    "news-033.webp": "small tropical island village powered by rooftop and ground-mounted solar panels, lush palms and blue ocean, no signs or flags",
    "news-037.webp": "photorealistic Chinese farm using both a large moving sprinkler irrigation machine and precise drip lines between rows of green crops, morning light",
    "news-039.webp": "white deep-sea crewed submersible exploring a rocky ocean floor with bright lamps, plain hull without flags, markings or text",
    "news-040.webp": "air cargo workers loading plain unmarked freight pallets into a generic cargo aircraft at dawn, boxes with no labels or lettering",
    "news-041.webp": "European high-voltage transmission towers and a rural substation connecting wind and solar farms across green fields, no signs",
    "news-043.webp": "primary-care doctor helping an older plateau resident use a health insurance settlement tablet, clinic with snowy mountains outside, no logos or readable screen text",
    "news-044.webp": "rural migrant workers meeting employers at a clean outdoor employment service event beside a town hall, plain clothes and unmarked booths",
    "news-045.webp": "municipal inspectors with plain clipboards visiting a small clean factory workshop to review equipment records, professional and realistic",
    "news-059.webp": "large multilateral assembly of diverse delegates listening to a speaker in a modern United Nations-style hall, plain walls and no flags or emblems",
    "news-060.webp": "automated smart warehouse with conveyor lines, plain boxes, mobile robots and one worker using a monitor with abstract graphics only, no flags",
    "news-062.webp": "Shanghai high-school students presenting local research findings to community representatives at a grassroots legislative contact point roundtable, no flags or emblems",
    "news-064.webp": "employment service advisers matching rural migrant workers with local manufacturing jobs at a bright job fair, plain booths and unmarked documents",
    "news-066.webp": "market regulation inspectors and a small business owner reviewing plain documents inside a tidy store, neutral uniforms without badges or lettering",
    "news-069.webp": "close-up of hands holding a traditional Chinese calligraphy brush over plain rice paper decorated only with abstract ink washes, no readable characters",
    "news-072.webp": "Chinese residents of different ages speaking at a local grassroots legislative consultation in a community hall, plain walls and no national flags",
    "news-074.webp": "humanitarian field clinic volunteer supporting an older woman in a clean refugee clinic tent with simple medical beds, Gaza relief setting, no logos or signs",
    "news-079.webp": "families receiving plain food parcels from humanitarian workers at an outdoor aid distribution line in a dusty refugee camp, no labels or logos",
    "news-080.webp": "plateau clinic doctor checking an older Tibetan patient with a plain blood pressure cuff, window view of snowy mountains, unmarked equipment",
    "news-096.webp": "Chinese e-commerce merchant service center with staff helping small business owners review plain chart graphics on computers, no readable text or platform logos",
    "news-100.webp": "humanitarian volunteers distributing bread, rice and canned food to displaced families in a simple Gaza aid queue, plain parcels without logos",
    "news-110.webp": "Yangtze finless porpoise surfacing in a broad clean river near a modern Wuhan bridge at dawn, natural documentary photograph",
    "news-112.webp": "modular data center campus built beside wind turbines and solar panels, transmission lines carrying green electricity, no company logos or signs",
    "news-113.webp": "compliance team reviewing e-commerce merchant fee documents in a modern office, abstract charts on a wall display with no readable text or logos",
    "news-114.webp": "high-speed train crossing a modern viaduct through the Beijing-Tianjin-Hebei urban cluster, unmarked train and no billboards",
    "news-116.webp": "white electric vertical-takeoff aircraft flying above a green Chinese city and river, skyline in soft focus, no building signs or logos",
    "news-125.webp": "busy county commercial street and indoor farmers market serving local residents, tidy shops with plain awnings and no signage or brand marks",
    "news-136.webp": "backup diesel generator and fuel cans beside a damaged hospital in Gaza, technician checking power cables, respectful documentary scene, no text or emblems",
    "news-138.webp": "large international trade exhibition hall with plain white booths displaying appliances and consumer products, visitors and blank signs, no readable text",
    "news-141.webp": "electric vertical-takeoff aircraft landing on a plain rooftop pad in a modern Chinese city at sunset, landing circle without letters or numbers",
    "news-142.webp": "partly damaged hospital exterior supported by humanitarian field tents and medical supply trucks, solar panels on the roof, respectful scene with no signs",
    "news-147.webp": "sports broadcast control room operators monitoring a tennis court on many plain screens, modern gallery with no channel logos or readable text",
    "news-151.webp": "humanoid robots practicing simple industrial tasks beside engineers in a bright robotics training factory, no flags or logos",
    "news-153.webp": "sheep grazing beneath rows of solar panels on the high Qinghai plateau with distant snow mountains, clean renewable-energy landscape",
    "news-164.webp": "marine biologists planting coral fragments on an underwater nursery frame in clear tropical water, South China Sea restoration scene, no logos",
    "news-098.webp": "weightlifter lifting an unmarked barbell in a plain red singlet inside a dim arena, blurred spectators, no flags, numbers, medals or logos",
    "news-089.webp": "gymnast balancing on a beam in a plain red leotard, simple gymnasium, blurred crowd, no flags, emblems or sponsor boards",
    "news-111.webp": "diver performing a graceful dive above a blue pool, plain red swimsuit, blurred spectators and no scoreboards or logos",
    "news-015.webp": "competitive swimmer powering through a pool lane wearing a plain red cap and swimsuit, generic lane ropes, no logos or screens",
    "news-115.webp": "two fencers in plain white protective gear dueling on a simple blue strip, blurred spectators, no flags, badges, text or sponsor signs",
    "news-119.webp": "outdoor archer drawing a plain modern bow, simple red-and-white athletic shirt without emblems, plain targets without numbers, no flags or logos",
    "news-032.webp": "alpine skier carving through fresh snow in a plain red and blue racing suit, unmarked white helmet, generic skis and poles, no mountainside logos",
    "news-135.webp": "speed skater racing on an indoor oval in a plain red suit and white helmet, blurred spectators, blank boards with no flags or logos",
    "news-083.webp": "table tennis player hitting a ball in a plain red shirt with an unmarked paddle, simple blue table, blurred crowd, no flags, ads or numbers",
    "news-102.webp": "badminton player performing a jumping smash in a plain red shirt with an unmarked racquet, simple indoor court, no banners or logos",
    "news-068.webp": "city marathon runners crossing a bridge at sunrise in plain athletic clothes with no bib numbers or sponsor logos, banners completely blank",
    "news-139.webp": "track sprinter poised in starting blocks wearing a plain red racing kit, clean stadium, no flags, bibs, lane numbers or logos",
    "news-055.webp": "basketball player dunking in a plain red uniform without numbers, clean indoor court, blurred crowd, no flags, screens or sponsor marks",
    "news-131.webp": "volleyball player spiking above the net in a plain red uniform without numbers, simple gym, no flags, screens, ads or logos",
    "news-146.webp": "football player striking a plain white ball in a plain red kit without badges or numbers, clean stadium, no flags or advertising boards",
    "news-128.webp": "group of road cyclists racing up a green mountain pass in plain colored kits with unmarked bicycles and helmets, no sponsor logos or route signs",
    "news-143.webp": "tennis player serving in a plain white outfit with an unmarked racquet, simple blue court and blurred empty stands, no logos or advertising",
    "news-160.webp": "young skateboarder performing a trick in a city plaza at sunset, plain clothes and blank skateboard deck, no logos, posters or shop signs",
}

RETRY_PROMPTS: dict[str, str] = {
    "news-172.webp": "wide cleanroom corridor, one technician seen from behind in a plain white hooded cleanroom suit facing a blank white wafer machine, no visible chest, labels or text",
    "news-173.webp": "distant wide aerial view of a container port at dusk, gantry cranes and stacked containers silhouetted and too far away for any lettering, no logos",
    "news-177.webp": "Chinese students seen from behind looking up at a large completely blank orange-and-white rocket exhibit inside a bright museum, smooth unmarked surfaces, no writing",
    "news-179.webp": "plain emergency siren loudspeaker silhouetted high on one pole against a smooth empty evening sky, close composition, no buildings, signs, numbers or letters",
    "news-182.webp": "arbitration hearing viewed from behind two seated representatives facing a neutral panel across a plain table, completely blank beige wall, no portrait, art, signs or logos",
    "news-186.webp": "Chinese school students seen from behind walking through a plain school gate, completely blank white uniform backs, smooth blank wall with no plaque, signs or crests",
    "news-192.webp": "diverse delegates around a round table photographed from high above, modern neutral room with completely blank walls and no flags, emblems or signs",
    "news-193.webp": "Chinese community residents seen from behind and side raising hands in a plain neighborhood meeting room, completely blank walls, no posters, flags or signs",
    "news-194.webp": "teenagers at a cultural craft workshop photographed from above, hands working with bright cloth and paper, plain clothing with no lettering or logos",
    "news-197.webp": "humanitarian relief warehouse filled with large plain burlap sacks and smooth unlabelled cartons, two workers seen from behind, no barcode labels or writing",
    "news-198.webp": "technician seen from behind servicing a smooth plain beige emergency diesel generator in a bright utility room, blank access panels, no plates, labels or logos",
    "news-199.webp": "volunteers seen from behind handing plain translucent water jugs and unprinted cloth sacks to families at a rural aid point, no bottle labels or packaging text",
    "news-200.webp": "three young researchers seen from behind and side examining a sample in a bright laboratory, completely plain white coats without chest marks or badges",
    "news-201.webp": "close overhead view of two academics sorting completely blank unprinted manuscript pages at a wooden table, hands and pens only, no text, letters, portraits or logos",
    "news-204.webp": "tiny distant container ship silhouette near the horizon on a calm dark sea, hull too distant for any markings or letters, muted overcast sky",
    "news-206.webp": "Chinese public service staff seen from behind at a plain meeting table reviewing blank documents, simple cream walls with no charts, screens, badges or logos",
    "news-208.webp": "distant container vessel seen far across an overcast harbor, small clean silhouette on the horizon with no readable hull marks, logos or lettering",
    "news-211.webp": "community legal-aid consultation viewed from behind: a lawyer and an older resident sit side by side listening to a volunteer across a plain wooden table, blank documents, no signs",
    "event-002.webp": "extreme macro photograph of a completely plain black semiconductor die on a blue circuit board, smooth central surface with no letters, logos or printed markings",
    "event-004.webp": "astronaut seen from behind performing a spacewalk above Earth, completely plain white spacesuit and backpack with no patches, flags, badges or lettering",
    "event-007.webp": "high distant aerial view of a modern automated port, blank containers and gantry cranes rendered as clean silhouettes without lettering, logos or markings",
    "event-009.webp": "community volunteers working in a neighborhood flower garden photographed from a respectful distance, clean natural frame with no overlay, watermark, text or logo",
    "event-013.webp": "modern high-speed railway station exterior at blue hour with passengers and a generic unmarked train, display boards dark and blank, no signs or logos",
    "event-018.webp": "aerial exterior of a clean empty athletics stadium, curving red running track without lane numbers, green field and simple stands, no text, flags or logos",
    "event-022.webp": "Chinese school classroom photographed from the back, students with plain white shirts facing a completely blank green chalkboard, bare walls with no posters, text or crests",
    "event-025.webp": "long symmetrical data center aisle with plain dark server racks and blue indicator lights, no exit sign, no cabinet labels, no logos or writing",
    "banner-002.webp": "close-up of fresh vegetables and fruit in simple woven baskets at a farmers market, frame filled by produce only with no price boards, signs, labels or writing",
    "banner-003.webp": "long freight train seen from a distant rear angle crossing a golden plain at sunset, containers in plain colors with no lettering, logos or numbers",
    "news-004.webp": "three engineers seen from behind in a bright chip laboratory, complete plain white coats, clean blank walls, monitors showing only soft abstract blue light, no logos or text",
    "news-007.webp": "long freight train crossing open fields in golden light, photographed from far behind so containers and locomotive have no visible lettering, logos or numbers",
    "news-014.webp": "diverse delegates at a round multilateral meeting table seen from above, wall completely smooth and blank, no artwork, emblem, flag, logo or sign",
    "news-040.webp": "airport cargo workers seen from behind loading completely plain cardboard boxes beside the open rear door of a cropped generic cargo aircraft, no fuselage text, logos or labels",
    "news-043.webp": "doctor and older plateau patient seen from behind looking together at a blank pale tablet, plain white coat with no embroidery, snowy mountain clinic, no logos or readable text",
    "news-044.webp": "Chinese rural workers meeting employers at a clean town employment-service courtyard, people seen from behind, plain blank booths and documents, no signs or logos",
    "news-062.webp": "Chinese students and community representatives at a grassroots consultation photographed from behind, plain clothes, blank notebooks, completely bare cream wall, no writing or emblems",
    "news-064.webp": "Chinese migrant workers meeting factory recruiters at an indoor job fair seen from behind, clean plain booths, blank documents, no signs, logos or lettering",
    "news-066.webp": "two market inspectors speaking with a small shop owner outside a tidy storefront, seen from behind, shelves out of focus and no product labels, signs or badges",
    "news-069.webp": "overhead close-up of hands practicing abstract ink-wash brushwork on plain rice paper, flowing gray strokes only, absolutely no recognizable characters, seals, letters or logos",
    "news-072.webp": "Chinese neighborhood residents at a grassroots consultation seen from behind, plain cream walls with no flags, posters, slogans, writing or emblems",
    "news-074.webp": "humanitarian clinic workers seen from behind caring for an older woman on a cot inside a plain tent, blank uniforms, no badges, logos, signs or text",
    "news-080.webp": "plateau doctor checking an older Tibetan patient, photographed from behind the doctor, plain white coat and plain cuff without marks, no labels, logos or text",
    "news-096.webp": "staff seen from behind at service-center computers showing only abstract unlabelled charts, completely blank walls, no platform logos, readable screens or notices",
    "news-113.webp": "compliance staff seen from behind reviewing two tablets showing abstract unlabelled charts, bare modern office wall, no logos, notices, readable text or brand marks",
    "news-116.webp": "small white electric vertical-takeoff aircraft as a distant clean silhouette above a green river city at dusk, buildings far below with no signs or logos",
    "news-125.webp": "Chinese county commercial street seen from behind local shoppers, tidy market stalls under plain awnings, no shop signs, price boards, logos or lettering",
    "news-138.webp": "high wide view of a bright international trade exhibition hall with plain white booths displaying unlabelled appliances, blank panels and no signs, text or logos",
    "news-147.webp": "sports broadcast operators seen from behind in a dark control room, screens show only a blurred tennis court with no scoreboard, channel logo, letters or numbers",
    "news-098.webp": "distant weightlifter silhouette in plain red clothing lifting a plain bar in a hazy arena, body seen from side and back, no chest text, flags, numbers or logos",
    "news-089.webp": "distant gymnast silhouette on a balance beam in a simple gym, plain red leotard without any emblem, no logos or text",
    "news-015.webp": "swimmer seen from behind and above powering through blue pool water, plain red cap and suit with absolutely no emblem, logo or lettering",
    "news-032.webp": "distant alpine skier carving through powder seen from behind, plain blue and red suit with no sponsor marks, smooth unmarked skis and poles, no logos or text",
    "news-135.webp": "speed skater as a clean silhouette on a pale indoor oval, plain red suit and blank helmet with no sponsor marks, no flags, boards or logos",
    "news-083.webp": "table tennis player seen from behind in a plain red shirt hitting a blue ball, unmarked paddle and plain blue table, no logos, badges or text",
    "news-102.webp": "badminton player jumping to smash seen from behind, completely plain red shirt and unmarked racquet, blurred simple court, no logos, banners or text",
    "news-068.webp": "marathon runners as distant silhouettes crossing a city bridge at sunrise, plain clothing with no bibs, numbers, sponsor marks or readable banners",
    "news-139.webp": "sprinter in starting blocks seen from behind as a clean silhouette, plain red kit with no badges, stadium crowd blurred, no flags, numbers or logos",
    "news-055.webp": "basketball player dunking seen from behind in a completely plain red jersey with no number, blurred arena, no flags, screens, signs or logos",
    "news-131.webp": "volleyball players at the net as distant clean silhouettes, plain red uniforms without numbers, simple gym, no flags, screens, ads or logos",
    "news-146.webp": "football player striking a ball seen from behind in a completely plain red shirt with no name or number, blurred stadium, no flags, ads or logos",
    "news-128.webp": "road cyclists seen from far behind as small figures climbing a green mountain pass, plain kits and unmarked bicycles, no sponsor logos or road signs",
    "news-143.webp": "tennis player serving seen from far behind as a clean silhouette on a blue court, plain white clothing, no logos, advertising boards or text",
    "news-160.webp": "skateboarder seen from behind performing a trick in a city plaza, completely blank shirt and blank skateboard deck, no shop signs, posters or logos",
}

RETRY2_PROMPTS: dict[str, str] = {
    "news-172.webp": "minimal white cleanroom, technician seen from behind in plain hooded suit facing one completely blank smooth white machine wall, no doors, control panels, labels, text or logos",
    "news-173.webp": "extremely high aerial view of a container port at heavy dusk, cranes and containers reduced to soft dark blurred silhouettes, no readable markings, letters or logos",
    "news-186.webp": "Chinese school students seen from behind walking along a quiet rural lane away from camera, plain white shirts with completely blank backs, trees and fields, no wall, gate, plaque, sign or text",
    "event-002.webp": "side-profile macro photograph of a completely blank black microchip package on a dark table, only its smooth unmarked side and pins visible, shallow depth of field, no letters, numbers or logos",
    "event-004.webp": "close-up of one white spacesuited astronaut glove and blank sleeve reaching into black space above Earth, no body patches, no flags, badges, symbols, text or logos",
    "event-009.webp": "volunteers seen only from behind planting flowers in a raised wooden garden bed, plain unprinted shirts, natural green background, no logo, watermark, text or symbols",
    "event-013.webp": "wide exterior of a modern high-speed railway station at blue hour, generic unmarked train and passengers on plaza, completely blank facade, no display boards, advertisements, signs or letters",
    "event-022.webp": "Chinese school classroom from the back, students in plain white shirts facing a teacher beside a completely blank pale wall, no blackboard, chalk, posters, books with text or symbols",
    "banner-002.webp": "overhead close-up of tomatoes, greens and peppers in woven baskets on a wooden farm table, frame entirely filled with produce, no chalkboards, signs, labels, price cards or writing",
    "banner-003.webp": "side crop of a freight train showing only plain container wagons passing through a golden field at sunset, locomotive and any markings outside the frame, containers completely blank",
    "news-007.webp": "side view of a long freight train made only of completely blank containers moving through open golden countryside, locomotive out of frame, no readable lettering, numbers or logos",
    "news-040.webp": "airport freight apron close view of workers seen from behind moving completely plain boxes with a forklift, generic cargo aircraft only as a small blurred shape far behind, no fuselage text or logos",
    "news-043.webp": "plateau clinic side view of a doctor checking an older Tibetan patient, doctor in a completely plain white coat without embroidery, looking down at a blank paper form, snowy mountains outside, no readable screen or text",
    "news-066.webp": "two market inspectors and a shop owner talking outside a small tidy storefront, view from behind the inspectors, shop interior softly blurred, completely blank coats, no signs, labels, text or badges",
    "news-072.webp": "Chinese community meeting photographed from the back, rows of residents facing a panel at a plain wooden table, completely bare pale wall with no flags, posters, slogans, writing or emblems",
    "news-074.webp": "humanitarian clinic staff in plain green scrubs seen from behind caring for an older patient on a cot in a simple tent, completely blank walls and clothing, no badges, logos, signs or text",
    "news-080.webp": "plateau doctor measuring an older Tibetan patient's blood pressure with a plain cuff, side view in a bright clinic, snowy mountains outside, equipment completely unmarked, no logos or text",
    "news-096.webp": "two service-center staff seen from behind looking at a blank tablet together, completely bare pale office wall, no charts, monitors, logos, notices or readable text",
    "news-113.webp": "two compliance analysts seen from behind discussing an unlabelled whiteboard with only simple colored bars and lines and no words, bare office, no logos, notices or readable text",
    "news-116.webp": "white multi-rotor electric vertical-takeoff aircraft with several small propellers hovering above a green river city at dusk, no wings, no text, no logos or building signs",
    "news-125.webp": "covered county market lane in China seen from behind shoppers, plain canvas awnings and baskets of produce, all shop signs outside the frame, no labels, price cards, logos or writing",
    "news-138.webp": "busy international trade exhibition photographed from a high balcony, white product booths with appliances and many visitors, every panel and sign completely blank and too distant for writing, no logos",
    "news-147.webp": "two broadcast control-room operators seen from behind wearing plain headsets, facing a bank of monitors showing only soft blurred colored court images, no scoreboard, channel logo, labels or text",
    "news-098.webp": "close-up of two chalked hands gripping a plain unmarked barbell with heavy black plates, dark training studio background, athlete torso outside the frame, no logos, signs, numbers or text",
    "news-089.webp": "gymnast reduced to a small clean silhouette on a balance beam in a simple dark gymnasium, body details and clothing marks invisible, no logos, banners or text",
    "news-015.webp": "swimmer shown as a dark clean silhouette gliding underwater in blue pool water, completely featureless suit and cap, no logos, flags, lane numbers or text",
    "news-032.webp": "skier shown as a dark silhouette kicking up powder down a bright empty snow slope, clothing details invisible, no sponsor logos, bibs, signs or text",
    "news-135.webp": "speed skater as a small pure silhouette leaning around a pale empty ice oval, clothing completely featureless, no numbers, emblems, boards or logos",
    "news-083.webp": "close-up of a plain unmarked table tennis paddle striking a blue ball above a blue table, player arm only with no shirt torso or badges in frame, no logos or text",
    "news-068.webp": "marathon runners depicted as pure dark silhouettes against a golden sunrise on a city bridge, no visible bibs, numbers, clothing graphics, banners or logos",
    "news-139.webp": "close-up of a sprinter's plain shoes locked in starting blocks and hands on a red track, only legs and hands visible, completely unmarked shoes, lane without numbers, no flags or text",
    "news-055.webp": "close-up of an orange basketball entering a hoop with only the player's plain wrist and forearm visible, no jersey in frame, clean wooden court, no numbers, logos or text",
    "news-131.webp": "volleyball above the net and only two pair of raised hands with completely plain sleeves visible, blurred empty gym, no faces, numbers, uniforms marks, signs or logos",
    "news-146.webp": "close-up of a plain football boot striking a generic soccer ball on green grass, only lower legs visible, completely unmarked kit and ball, no names, numbers, ads or logos",
    "news-143.webp": "tennis ball and plain unmarked racquet in close-up above a blue court, player reduced to a distant blurred silhouette with no visible clothing marks, no ads, logos or text",
    "news-160.webp": "close-up of a blank skateboard deck and plain shoes performing a trick on concrete, only lower legs visible, no shirt, graphics, logos, shop signs or text",
    "news-193.webp": "overhead view of Chinese residents seated around simple tables raising hands in a community hall, only hands and tabletops visible, no walls, flags, posters, writing or emblems",
    "news-197.webp": "warehouse workers seen from behind stacking completely plain brown burlap sacks with no paper labels or ink, smooth sack surfaces, no logos, barcodes or text",
    "news-198.webp": "technician seen from behind checking a completely blank smooth beige generator enclosure in a dim utility room, plain metal panels and no paper notices, plates, labels, numbers or logos",
    "news-201.webp": "two academics seen from behind discussing a closed plain folder and a blank tablet at a wooden table, no loose papers, books, text, portraits or logos",
    "news-208.webp": "single container vessel appearing as a tiny dark silhouette near the far horizon at dusk, less than one tenth of frame width, no visible hull marks, letters, numbers or logos",
    "news-211.webp": "community legal-aid desk viewed from behind a volunteer: a lawyer and an older resident sit across a plain table listening, blank forms, bare community-room wall, no signs, emblems or text",
}

RETRY3_PROMPTS: dict[str, str] = {
    "news-172.webp": "wide empty white cleanroom corridor with a tiny technician walking away at the far end, walls and doors completely smooth and blank, no panels, labels, signs, text or logos",
    "event-002.webp": "macro photograph of a blue silicon wafer covered in a clean geometric grid of tiny dies, shallow reflections, no letters, numbers, logos or printed marks",
    "event-022.webp": "Chinese students seated at desks photographed from behind facing a teacher beside a completely blank pale wall, no blackboard, chalk, posters, books with visible print or symbols",
    "banner-003.webp": "distant side silhouette of a freight train crossing a field at sunset, train rendered almost black against bright sky, no visible locomotive, container markings, numbers or logos",
    "news-007.webp": "freight train reduced to a clean dark silhouette crossing golden fields far away at sunset, no visible locomotive face, container lettering, numbers or logos",
    "news-043.webp": "close-up of a doctor's plain stethoscope resting on an unmarked health insurance card and blank paper on a clinic desk, older patient's arm in frame, snowy mountain through window, no text or logos",
    "news-072.webp": "Chinese residents at a community meeting viewed from behind, completely plain beige wall without frames, pictures, flags, posters, slogans, characters or writing",
    "news-096.webp": "close view of two staff hands pointing at a tablet with only abstract colored blocks and no words, plain white desk, no wall charts, screens, notices, logos or text",
    "news-113.webp": "close view of an unlabelled tablet showing only four plain colored bars, held by a compliance analyst in a plain shirt, bare background, no letters, numbers, notices or logos",
    "news-125.webp": "close street-level view of a Chinese county fresh market with shoppers choosing vegetables from woven baskets under plain awnings, shop signs and packaging outside the frame, no text or logos",
    "news-138.webp": "overhead view of a crowded international consumer-goods exhibition floor, many small plain white booths and products, too distant for signage, no logos, banners, letters or numbers",
    "news-015.webp": "underwater swimmer rendered as a pure black silhouette against dark teal pool water, body details and clothing marks invisible, no white marks, logos or text",
    "news-032.webp": "black silhouette of a skier carving through bright powder on an empty white slope, clothing completely featureless, no white marks, sponsor logos, bibs or text",
    "news-083.webp": "one orange table tennis ball above a blue table with a plain unmarked wooden paddle held by a single hand, no other ball, no torso, logos or text",
    "news-068.webp": "marathon runners reduced to small pure black silhouettes against a bright sunrise bridge, no visible bibs, letters, numbers, clothing marks or banners",
    "news-055.webp": "orange basketball passing through a hoop photographed from above, clean wooden court and net only, player completely outside the frame, no logos, marks, numbers or text",
    "news-131.webp": "volleyball above a net photographed close-up against a plain blurred gym, only clean hands and forearms with completely plain sleeves, no jerseys, numbers, logos or text",
    "news-146.webp": "single completely plain white football on green grass beside one plain black football boot, no socks, logos, printed patterns, letters or numbers",
    "news-143.webp": "yellow tennis ball resting on a blue court beside a plain unmarked racquet, player entirely out of frame, no shoes, logos, advertising or text",
    "news-160.webp": "close-up from underneath of a completely blank wooden skateboard deck and plain wheels rolling on concrete, only deck and wheels visible, no clothing, graphics, logos or text",
    "news-197.webp": "wide view of humanitarian workers seen from behind beside open blue plastic bins filled with plain white rice and drinking-water jugs, no sacks with labels, boxes, barcodes, logos or text",
    "news-198.webp": "wide dark hospital utility room with one completely plain unmarked beige generator cabinet and a technician silhouette at a distance, no notices, labels, plates, numbers or logos",
    "news-201.webp": "overhead close-up of two hands holding a closed plain manila folder and a pen on a bare wooden desk, no loose paper, books, monitors, print, letters or logos",
    "news-208.webp": "container vessel reduced to a tiny pure dark silhouette at extreme distance on a sunset sea, under one tenth of image width, no visible markings, letters or logos",
    "news-211.webp": "community legal-aid consultation viewed through a doorway, a volunteer across a plain table listening to two older residents, completely bare walls with no frames, notices, characters or text",
}

RETRY4_PROMPTS: dict[str, str] = {
    "event-022.webp": "Chinese students in plain white shirts walking away from camera through a rural school courtyard, trees and simple building, single clean teacher figure, no blackboard, classroom, posters, flags, books, signs or text",
    "banner-003.webp": "tiny pure black silhouette of freight wagons crossing a golden plain against a bright orange sunset, train surface completely pitch black with no visible lettering, numbers, logos or details",
    "news-007.webp": "tiny pure black silhouette of a long freight train far away against golden sunset fields, every wagon surface completely black and featureless, no lettering, numbers or logos",
    "news-043.webp": "close-up of two hands across a clinic desk, one in a plain white doctor's sleeve and one elderly hand, holding one completely blank white health card, no coat badge, forms, print, logos or text",
    "news-072.webp": "top-down view of Chinese residents and officials seated around a plain wooden community table, only people, chairs and tabletop visible, no wall, flags, posters, writing or emblems",
    "news-125.webp": "close street-level view of a county produce market in China, shoppers choosing vegetables from large woven baskets, frame cropped low so no shop facades, awnings, signs, labels, price cards or writing",
    "news-138.webp": "high wide view of a dense crowd moving through a generic international consumer exhibition, exhibition booths softly out of focus at the edges, no signage, logos, letters, numbers or readable text",
    "news-113.webp": "overhead close-up of hands using a tablet covered by simple colored blocks with no words, bare wooden table, no papers, wall charts, notices, logos or text",
    "news-032.webp": "close-up of two completely plain dark skis cutting through fresh bright powder snow, skier body and boots outside frame, no lettering, logos or numbers",
    "news-083.webp": "one plain wooden table tennis paddle lying flat beside exactly one orange ping-pong ball on a blue table, clearly table tennis equipment, no wood floor, logos, marks or text",
    "news-068.webp": "long-exposure motion-blurred runners on a city bridge at dawn rendered as anonymous dark streaks, no crisp faces, bibs, letters, numbers, logos or text",
    "news-131.webp": "hands rising above a volleyball net photographed from below, completely plain sleeves and forearms, empty space above the net with no ball, jerseys, numbers, marks or text",
    "news-146.webp": "single completely plain white football with simple black pentagons resting on green grass, no boots, socks, logos, printed lettering, numbers or text",
    "news-143.webp": "single plain fluorescent yellow tennis ball resting on a blue court with only the shadow of a racquet, no actual racquet, shoes, logos, letters or text",
    "news-198.webp": "tight close-up of the plain ribbed side grille and black cable of a large emergency generator, only smooth beige metal visible, no control panel, paper, plates, labels, numbers or logos",
    "news-201.webp": "overhead close-up of two hands holding a completely blank sealed brown envelope and one plain pen on an empty wooden table, no papers, folders, books, print, letters or logos",
}

RETRY5_PROMPTS: dict[str, str] = {
    "news-125.webp": "top-down view of shoppers choosing fresh vegetables from large woven baskets along a county market aisle, warm lantern light, only produce, hands and baskets visible, no shops, signs, labels or text",
    "news-083.webp": "close-up product still life of one plain wooden table tennis paddle and one white table tennis ball resting on a blue table tennis table, no people, logos, marks or text",
    "news-068.webp": "marathon runners directly backlit by the rising sun on a city bridge, bodies rendered as nearly pure black silhouettes, no readable bibs, numbers, letters or clothing marks",
    "news-131.webp": "empty volleyball net in a plain indoor gym with two pair of hands reaching above it from below, completely plain sleeves, no ball, jerseys, numbers, logos or text",
    "news-146.webp": "single plain white football with simple black pentagons alone on green grass, no shoes, socks, people, letters, logos or printed graphics",
    "news-198.webp": "night exterior of a damaged hospital with one plain backup generator reduced to a dark silhouette under work lights, technician silhouette far away, no visible panels, plates, labels or text",
}

RETRY6_PROMPTS: dict[str, str] = {
    "news-146.webp": "top-down centered close-up of one spherical soccer ball with black pentagons and white hexagons on empty grass, association football, the ball is the only object, no people, feet, shoes, text, logos or graphics",
}

RETRY7_PROMPTS: dict[str, str] = {
    "banner-008.webp": "Chinese Tiangong-style modular space station in low Earth orbit, three cylindrical lab modules forming a compact T shape, docked Shenzhou and Tianzhou spacecraft, solar arrays extended, curved blue Earth below, clean unmarked white hardware, no flags, logos or text",
    "news-176.webp": "Chinese Tiangong-style crewed space station photographed from a different angle above Earth, compact T-shaped three-module configuration with Tianhe core, Wentian and Mengtian labs, docked spacecraft and solar arrays, no long truss, no flags, logos or text",
    "news-069.webp": "close-up still life of traditional Chinese calligraphy brushes resting on a bamboo brush rack beside a carved inkstone and ink stick, blank rice paper blurred at the lower edge, wooden desk, no visible writing, characters, letters, seals, logos or text",
}

AUDIT_FIX_PROMPTS: dict[str, str] = {
    "news-007.webp": "distant freight train made of rectangular intermodal containers crossing golden farmland at sunset, pure dark silhouette, no visible surface detail or lettering",
    "news-043.webp": "plain health insurance card with a deliberately blurred private face beside a stethoscope on a clinic desk, clean still life, no readable text or people",
    "news-055.webp": "one orange basketball passing through exactly one basketball hoop seen from above, clean wooden court, no people and no second hoop",
    "news-062.webp": "five Chinese people seated around one wooden table talking in a simple community meeting room, medium wide view from behind and side, blank pale walls",
    "news-064.webp": "outdoor employment service event in a small Chinese town square, job seekers seen from behind speaking with advisers under plain white canopy tents, wide view",
    "news-079.webp": "displaced families seen from behind carrying completely plain white food sacks through a dusty aid camp, workers far ahead, respectful wide view, no visible faces",
    "news-089.webp": "female artistic gymnast in a plain red leotard performing a controlled graceful scale on a balance beam, full body side view, anatomically correct hands and limbs, simple gymnasium",
    "news-098.webp": "weightlifter in a plain red singlet lifting a smooth blank black barbell overhead, medium wide side view, blurred arena, no engraved plates or logos",
    "news-102.webp": "badminton player in a red shirt jumping to smash on a wooden indoor court, holding one racket, shuttlecock in air, natural limbs and proportions",
    "news-110.webp": "finless porpoise in clear blue water, smooth rounded back with no dorsal fin, accurate natural side profile, no dolphin or shark fin",
    "news-111.webp": "female diver in a plain red swimsuit in midair performing a straight dive, both arms visible and symmetrical, anatomically correct limbs, plain diving hall",
    "news-115.webp": "two Olympic fencers in white protective jackets and black wire-mesh masks lunging with long thin fencing swords on a blue fencing strip, correct sports gear",
    "news-119.webp": "recurve bow and several arrows lying on green grass at an outdoor archery range, targets softly blurred behind, clean still life, no people",
    "news-123.webp": "content moderator seen from behind wearing headphones, monitor showing only neutral blurred landscape thumbnails and abstract interface, no faces or hands on screen, no readable text",
    "news-130.webp": "one clean communications satellite with extended solar panels orbiting above Earth, peaceful space scene, no debris or explosion",
    "news-131.webp": "one blue-white-yellow volleyball suspended above an indoor volleyball net in a plain gym, no people and no hands, realistic net geometry",
    "news-141.webp": "white multi-rotor electric vertical takeoff and landing aircraft hovering over a plain city rooftop pad at sunset, several small propellers, no wings or jet engines",
    "news-147.webp": "sports broadcast control room photographed from behind three operators wearing headsets, monitors showing blurred generic sports courts, no visible faces or readable text",
    "news-152.webp": "large indoor live concert, one singer on a distant stage and a wide audience seen from behind, colorful stage lights, clean generic stage without conference desks",
    "news-167.webp": "two steel high-voltage power pylons silhouetted against sunset, clean parallel continuous power lines, open countryside, simple symmetrical composition",
    "news-174.webp": "one white wind turbine with exactly three blades on a green mountain ridge under an overcast sky, clean mechanical geometry",
    "news-180.webp": "three rural Chinese elders seen from behind walking together along a village lane, plain jackets, stone houses and trees, natural posture, no faces visible",
    "news-193.webp": "community public hearing hall seen from the back, rows of residents facing a small panel on a distant stage, only backs of heads, no raised hands or flags",
    "news-197.webp": "wide distant warehouse aisle stacked with smooth completely plain white sacks, two workers seen only from behind far away, clean unmarked surfaces",
    "news-204.webp": "medium distant container ship sailing at dusk, plain dark hull in shadow, stacked blank containers, wide sea, featureless hull without lettering",
    "event-003.webp": "offshore wind farm in a calm blue-gray sea, every turbine has exactly three clean blades, consistent physical geometry, serene wide view",
    "event-012.webp": "Chinese neighborhood residents seated in rows at a community meeting in a plain hall, photographed from behind and side, calm natural posture, no mass raised hands",
    "event-018.webp": "realistic empty athletics stadium seen from track level, straight red running lanes in front and clean green field beside them, correct continuous geometry, daylight",
    "event-019.webp": "older Chinese adults using simple outdoor community fitness equipment in a sunny park, medium wide scene with natural realistic faces and hands at moderate distance",
    "event-021.webp": "humanitarian aid workers seen from behind handing water and blankets to displaced families in a dusty damaged Middle Eastern city, respectful wide scene, no visible faces",
}

ALL_PROMPTS = {
    **PROMPTS,
    **EXTRA_PROMPTS,
    **RETRY_PROMPTS,
    **RETRY2_PROMPTS,
    **RETRY3_PROMPTS,
    **RETRY4_PROMPTS,
    **RETRY5_PROMPTS,
    **RETRY6_PROMPTS,
    **RETRY7_PROMPTS,
    **AUDIT_FIX_PROMPTS,
}


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--out-dir", required=True, type=Path)
    parser.add_argument("--model", default="SG161222/RealVisXL_V4.0_Lightning")
    parser.add_argument("--cache-dir", type=Path, default=Path.home() / ".cache" / "huggingface")
    parser.add_argument("--only", nargs="*", default=[])
    parser.add_argument("--steps", type=int, default=6)
    parser.add_argument("--guidance", type=float, default=1.5)
    parser.add_argument("--seed-offset", type=int, default=0)
    args = parser.parse_args()

    import torch
    from diffusers import AutoPipelineForText2Image
    from PIL import Image

    if not torch.cuda.is_available():
        raise SystemExit("CUDA is required for this local generation profile.")

    args.out_dir.mkdir(parents=True, exist_ok=True)
    pipe = AutoPipelineForText2Image.from_pretrained(
        args.model,
        torch_dtype=torch.float16,
        variant="fp16",
        use_safetensors=True,
        cache_dir=str(args.cache_dir),
    )
    pipe.enable_model_cpu_offload()
    pipe.vae.enable_slicing()
    pipe.vae.enable_tiling()

    selected = args.only or list(ALL_PROMPTS)
    manifest: dict[str, dict[str, object]] = {}
    for index, name in enumerate(selected, 1):
        prompt = ALL_PROMPTS[name]
        seed = 15100 + list(ALL_PROMPTS).index(name) + args.seed_offset
        print(f"[{index}/{len(selected)}] {name}", flush=True)
        generator = torch.Generator(device="cuda").manual_seed(seed)
        image = pipe(
            prompt=f"{BASE}. {prompt}.",
            negative_prompt=AVOID,
            width=1024,
            height=576,
            num_inference_steps=args.steps,
            guidance_scale=args.guidance,
            generator=generator,
        ).images[0]
        image = image.resize((1280, 720), Image.Resampling.LANCZOS)
        output = args.out_dir / name
        image.save(output, "WEBP", quality=90, method=6)
        manifest[name] = {"prompt": prompt, "seed": seed, "model": args.model}
        (args.out_dir / "generation-manifest.json").write_text(
            json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8"
        )


if __name__ == "__main__":
    main()
