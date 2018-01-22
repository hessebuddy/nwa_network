from __future__ import division
from collections import defaultdict
import csv
import re


with open('airports1.csv', 'rb') as f:
    reader = csv.reader(f)
    airportDic = defaultdict(list)
    for line in reader:
        key = re.sub(r'\s+', '', line[4])
        valAirpot = line[11]
        airportDic[key].append(valAirpot)
        print airportDic

