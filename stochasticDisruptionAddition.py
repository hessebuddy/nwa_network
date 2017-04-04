import csv

with open('dep_delays_simul_SLC_20140717.csv', 'rb') as csvfile, open('dep_delays_simul_SLC_20140717_multi3.csv', 'wb') as f1:
    writer1 = csv.writer(f1)
    count =0
    for row in csvfile.readlines():
        count = count +1
        newrow = row.rstrip('\r\n')
        alist = []
        if count < 3:
            array1 = newrow.split(',')
            writer1.writerow(array1)
        if count >= 3:
            for i in range(0,72):
                array = newrow.split(',')
                part = array[i]
                p = float(part)
                if 0 < p < 15:
                    p = p*12
                elif 15 <= p < 30:
                    p = p*10
                elif 30 < p:
                    p = p*8
                alist.append(p)
                print alist
            writer1.writerow(alist)



