// 图标母版重导出链：SVG 母版 -> 1024 PNG（resvg 光栅），再由 PIL 切密度铺 res/
// 依赖：npm i @resvg/resvg-js（在本目录跑 node raster.js）
const { Resvg } = require('@resvg/resvg-js');
const fs = require('fs');
const path = require('path');
const dir = __dirname;
for (const v of ['full', 'fg', 'mono']) {
  const svg = fs.readFileSync(path.join(dir, v + '-1024.svg'), 'utf8');
  const r = new Resvg(svg, { fitTo: { mode: 'width', value: 1024 } });
  fs.writeFileSync(path.join(dir, v + '-1024.png'), r.render().asPng());
  console.log('rendered', v);
}
