// harga_lensa = harga jenis lensa + tambahan coating
const JENIS_LENSA = { 'Single Vision': 150000, Bifocal: 350000, Progresif: 750000 };
const COATING = { Tanpa: 0, 'Anti-Radiasi': 100000, Photochromic: 250000 };

const hargaLensa = (jenis, coating) => JENIS_LENSA[jenis] + COATING[coating];

module.exports = { JENIS_LENSA, COATING, hargaLensa };