import test from 'node:test';
import assert from 'node:assert/strict';
import { printBars } from '../src/scripts/bar-ink.ts';

test('Hatching leaves data, solid lead series and explicit styles alone',()=>{
  const single={type:'bar',data:[0,null,-2],itemStyle:{color:'#923'}};
  const line={type:'line',data:[3]};
  const lead={type:'bar'},second={type:'bar'},third={type:'bar'};
  const own={type:'bar',itemStyle:{decal:{symbol:'circle'}}};
  printBars({series:single});
  assert.deepEqual(single.data,[0,null,-2]);
  assert.ok(single.itemStyle.decal);
  assert.equal(single.itemStyle.color,'#923');
  printBars({series:[line,lead,second,third,own]});
  assert.ok(!line.itemStyle && !lead.itemStyle);
  assert.equal(second.itemStyle.decal.rotation,-third.itemStyle.decal.rotation);
  assert.deepEqual(own.itemStyle.decal,{symbol:'circle'});
  assert.doesNotThrow(()=>printBars({xAxis:{}}));
});
