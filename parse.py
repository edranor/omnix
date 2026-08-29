import csv
with open('/home/robert/Documents/Omnix/Transfers/en_coins_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_series_342741-19367E1952_-_11th_King_George_VI_csv_include_minor_true.csv', 'r') as f:
    reader = csv.reader(f)
    for i in range(5): next(reader)
    header = next(reader)
    row = next(reader)
    for h, v in zip(header, row):
        print(f"{h}: {v}")
