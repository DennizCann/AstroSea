// Build the server-only place index from GeoNames (CC BY 4.0).
// Inputs: cities500.txt and countryInfo.txt from https://download.geonames.org/export/dump/
const { readFileSync, writeFileSync } = require("node:fs");
const { gzipSync } = require("node:zlib");
const { join } = require("node:path");
const { placeKey } = require("../zodiac-place-service");

const [cityFile, countryFile] = process.argv.slice(2);
const countries = {};
for (const line of readFileSync(countryFile, "utf8").split(/\r?\n/)) {
  if (!line || line.startsWith("#")) continue;
  const [code, , , , name] = line.split("\t");
  countries[code] = { name, cities: [] };
}

for (const line of readFileSync(cityFile, "utf8").split(/\r?\n/)) {
  if (!line) continue;
  const [
    id, name, asciiName, alternateNames, latitude, longitude, featureClass,
    featureCode, countryCode, , , , , , , , , zone,
  ] = line.split("\t");
  if (featureClass !== "P" || ["PPLQ", "PPLH"].includes(featureCode) || !countries[countryCode] || !zone) continue;
  const canonicalKey = placeKey(name);
  const aliases = [...new Set([asciiName, ...alternateNames.split(",")].map(placeKey))]
    .filter(alias => alias && alias !== canonicalKey);
  countries[countryCode].cities.push([Number(id), name, Number(latitude), Number(longitude), zone, aliases]);
}

writeFileSync(
  join(__dirname, "../data/zodiac-places.json.gz"),
  gzipSync(JSON.stringify(countries), { level: 9 }),
);
