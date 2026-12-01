# GeoNames place index

[zodiac-places.json.gz](zodiac-places.json.gz) is derived from the GeoNames geographical database under the [Creative Commons Attribution 4.0 license](https://creativecommons.org/licenses/by/4.0/). It contains selected fields from the [cities500 data and country information files](https://download.geonames.org/export/dump/). Place aliases are normalized for search and the resulting index is compressed.

To refresh from those source files, run `node scripts/build-zodiac-places.js path/to/cities500.txt path/to/countryInfo.txt` from the Functions directory.
