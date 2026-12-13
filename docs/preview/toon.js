// One shared kitten rig. All artwork uses a 220 × 280 coordinate system.
function toon(stage, animated=false, coat='ginger', expression='cute') {
  const tux=coat==='tux', gray=coat==='gray'
  const ink=tux?'#111d36':'#192e52', pink='#ff8490', red='#ff5361'
  const fur=tux?'#363e53':gray?'#abbcd0':'#ffae52'
  const milk=tux?'#fffdf7':gray?'#f5faff':'#fff2d6'
  const gold='#ffd451', aqua='#68dcdb', plum='#b796ff', green='#91d36a', orange='#ff763a'
  const path=(d,fill='none',w=3)=>`<path d="${d}" fill="${fill}" stroke-width="${w}"/>`
  const oval=(x,y,r,h,fill,w=0)=>`<ellipse cx="${x}" cy="${y}" rx="${r}" ry="${h}" fill="${fill}" stroke-width="${w}"/>`
  const group=(name,art)=>`<g class="${name}">${art}</g>`
  const mirror=art=>art+`<g transform="translate(220 0) scale(-1 1)">${art}</g>`
  const star=(x,y,r)=>`<g transform="translate(${x} ${y}) scale(${r/10})">`+path('M0-12Q2-2 10 0Q2 2 0 12Q-2 2-10 0Q-2-2 0-12',gold,2)+'</g>'
  const [cactus,camel,pirate,fish,champ,mermaid]=Array.from({length:6},(_,i)=>stage===i)
  const suit=cactus?green:fish?orange:fur
  const body=path('M72 172Q47 239 77 259Q110 276 143 259Q173 239 148 172Z',suit,3.8)
    +oval(110,221,30,37,cactus?'#c5ed85':milk)
    +mirror(oval(89,264,16,10,milk,3.5))
  const tail=path('M71 164Q42 228 85 250Q112 265 155 245L153 224Q157 195 149 164Z',aqua,3.8)
    +path('M75 219q9 12 18 0q9 12 18 0m-21 17q9 12 18 0q9 12 18 0','none',2)
    +group('fluke',path('M146 235Q146 206 178 203Q183 222 165 234Q190 232 194 255Q161 265 146 235Z',plum,3.6))
  const sleeve=path('M65 188Q38 212 54 224Q70 236 80 201',mermaid?aqua:suit,3.8)
    +path('M51 211Q59 206 71 219Q52 237 51 211',milk,0)
  const bottle=group('toast',`<g transform="rotate(13 163 203)">`
    +path('M150 154v10q-11 5-11 16v43q0 7 8 7h30q8 0 8-7v-43q0-12-11-16v-10Z','#86ddff',3.5)
    +path('M149 147h26q3 0 3 4v7h-32v-7q0-4 3-4','#339cfc')
    +path('M139 181h46v22h-46Z','white',2)
    +`<text x="162" y="196" text-anchor="middle" fill="${ink}" stroke="none" font-family="Arial,sans-serif" font-size="10.8" font-weight="900">WOTAH</text></g>`
    +oval(181,215,11,12,milk,3))
  const fin=group('fin',path('M61 201Q16 159 14 204Q12 242 61 218Z',orange,3.6)
    +path('M44 204l-17-7m16 15-16 3','none',2.4))
  const scarf=path('M61 172Q55 198 114 207Q151 202 159 175Z','#d76344')
    +path('M66 183l10 9 10-5 11 9 12-6 12 6 13-9 10 3', 'none',2)
    +path('M121 204l-6 19m15-21 2 18','#d76344',4)
  const medal=path('M78 178l27 49h10l27-49h-16l-16 28-16-28Z','#4a95ed')
    +group('medal',oval(110,226,19,19,gold,3.4)+path('M110 214l4 8 9 1-7 6 2 9-8-5-8 5 2-9-7-6 9-1Z','#ed9733',1.8))
  const belt=path('M63 230q47 10 94 0v15q-47 10-94 0Z','#996348')+path('M96 231h28v21H96Z',gold)+path('M104 239h12v5h-12Z',ink,0)
  const pack=mirror(path('M59 186Q33 180 33 202l-4 29 38 6Z','#c58447')+path('M35 197l12 10 10-6'))
  const ears=mirror(path('M32 98Q26 57 40 27Q44 19 88 58Z',fur,3.8)+path('M42 79Q41 52 47 39L73 60Z',pink,0))
  const markings=tux
    ?path('M34 134C106 130 93 79 110 79C127 79 114 130 186 134Q170 175 110 179Q50 175 34 134',milk,0)
    :path('M34 134Q48 118 77 124Q110 98 143 124Q172 118 186 134Q170 175 110 179Q50 175 34 134',milk,0)
      +path('M102 52Q110 98 118 52M81 56Q91 91 94 53M126 53Q129 91 139 56',gray?'#657e9e':'#e36d32',0)
      +(gray?mirror(path('M33 95Q67 105 31 105M30 111Q62 119 30 120','#657e9e',0)):'')
  const cute=camel && expression==='cute'
  const pout=camel && (expression==='pout' || expression==='extra')
  const extra=pout && expression==='extra'
  const face=path('M32 91Q45 50 110 50Q175 50 188 91Q214 173 110 181Q6 173 32 91Z',fur,3.8)
    +markings
    +mirror(oval(62,137,13,8,'#ff9493')+path('M52 128l-22-5m21 14-21 6','none',2.8))
    +(pout?'':path('M103 118Q110 114 117 118L110 125Z','#ed6671',1.8))
  const eye=group('blink',(tux?oval(76,108,13,17,'#ffe39a',1.8):'')+oval(76,108,11,15,ink)+oval(80,101,3.6,4,'white'))
  const sleepy=group('blink',path('M61 103Q70 133 89 108Z',ink)+path('M58 103l34 5')+oval(70,108,2,2,'white'))
  const tear=group('tear',path('M71 121q-15 24 0 24t0-24','#77d8ff',2.2)+oval(68,136,2,3,'white'))
  const wink=path('M63 112q12-12 25-2','none',4)
  const patch=path('M34 86Q92 122 165 72','none',5)+path('M53 98Q79 87 95 94Q94 124 72 124Q51 123 53 98',ink)
  const lit=art=>tux?art.replaceAll('stroke-width="','stroke="#ffe39a" stroke-width="'):art
  const eyes=camel?mirror(lit(sleepy)):mirror(eye).replace(eye,pirate?patch:champ?lit(wink):eye)
  const smile=path('M90 128q10 10 20-2 10 12 20 2')
  const mouth=cactus?path('M98 140q12-13 24 0'):fish?oval(110,138,7,10,'#b9465d',3):
    camel?path('M103 132q-1 18 12 11l2-11',pink)+path('M96 135q13-9 28 0'):champ?smile:
    path('M91 127q19 7 38 0-1 34-19 34t-19-34','#ae3755',3.5)
    +path('M98 147q12-8 24 0-12 24-24 0',pink,0)+mirror(path('M95 130l4 10 5-9','white',0))
  const hat=path('M23 79Q43 69 110 61Q180 61 198 82L171 91Q109 64 41 96Z',red)
    +path('M24 85Q-3 65 28 60Q59 58 76 24Q86 9 110 17Q134 9 144 24Q161 58 192 60Q223 65 196 85Q110 45 24 85Z',ink)
    +path('M27 67Q62 65 81 30Q87 18 110 25Q133 18 139 30Q158 65 193 67','none',0).replace('stroke-width="0"','stroke="#ffda59" stroke-width="4"')
    +path('M95 39l1-8 8 5h12l8-5 1 8Q134 55 110 55T95 39',milk,0)+mirror(oval(104,44,3,4,ink))
    +group('ribbon',path('M35 86Q13 78 7 108L25 99Q11 106 18 125Q39 111 35 86',red)+oval(35,86,10,10,red,3))
  const hood=path('M23 116Q8 52 51 44Q110 13 169 44Q212 52 197 116L183 91Q110 22 37 91Z',suit,3.5)
  const flower=group('flower',Array.from({length:5},(_,i)=>`<g transform="rotate(${i*72} 162 47)">${oval(162,35,8,11,'#ff7096',2)}</g>`).join('')+oval(162,47,7,7,gold,2))
  const spikes=mirror(path('M26 61l-12-6m17 16-14 3m55-33-4-12m-13 18-7-13m35 15-3 9m-29 1-8 4','none',2.5))
  const crest=path('M86 46Q92 10 119 9Q143 11 136 52Z',orange,3.6)+path('M103 39l8-17m11 18 3-16')
  const headband=path('M35 76Q100 19 185 76L181 63Q107 9 39 61Z','#bf6341')
    +mirror(oval(62,60,8,9,gold,2.4)+oval(87,50,8,9,gold,2.4)+path('M29 79l-9 27h18Z','#de7549')+oval(29,77,6,6,gold,2))+oval(110,47,8,9,gold,2.4)
  const shell=path('M62 75Q31 75 40 58Q34 42 51 41Q59 27 70 40Q88 36 83 55Z',pink)
    +path('M49 54l12 16m0-23 2 23m11-21-9 20','none',2)+oval(64,72,6,6,'white',2)
  const top=[hood+spikes+flower,headband,hat,crest+hood+path('M88 37Q106 31 130 37l-6 18q-12-4-29 0Z',milk,2),star(180,32,12),shell][stage]
  const accessories=[mirror(path('M81 232l-6 5m15 7-3 6')),scarf,belt,'',medal,mirror(oval(94,198,14,11,plum,2.6))][stage]
  // The camel lifts its chin. Shift the muzzle up and sideways with the gaze.
  function camelFace(){
    const brow=lit(path('M53 90Q62 79 85 81M123 80Q142 77 153 85','none',5))
    const lid=extra?'M57 105Q70 98 88 104Q75 117 57 105Z':'M57 105Q70 95 88 103Q76 121 57 105Z'
    const gaze=group('blink',path(lid,'white',2.4)
      +path(extra?'M69 102Q72 114 81 102Z':'M69 100Q70 116 82 101Z',ink,2)
      +oval(78,103,1.7,1.7,'white')
      +path(extra?'M55 105Q67 98 89 104':'M55 105Q70 95 89 103','none',3.3))
    const eyes=brow+gaze+'<g transform="translate(66 -1)">'+gaze+'</g>'
    const nose=path('M104 114Q111 110 118 114L111 121Z','#ed6671',1.9)
    const lip=extra
      ?path('M78 138C94 139 119 136 135 128C146 127 143 139 133 144C117 151 90 148 78 138Z',pink,3)
       +path('M76 137Q102 146 139 132M81 132Q76 131 73 139','none',3)
       +path('M116 143Q125 142 128 140','none',1.8).replace('<path','<path stroke="white"')
      :path('M84 136Q114 140 133 136C139 135 141 140 133 143Q111 149 84 136Z','#ff98a0',2.7)
       +path('M82 136Q108 140 135 136M85 132Q80 132 79 138M140 130Q144 132 144 136','none',2.5)
    return '<g transform="translate(6 -3)">'+eyes+nose+lip+'</g>'
  }
  const roundEye=group('blink',(tux?oval(76,110,12.5,12.5,'#ffe39a',1.8):'')
    +oval(76,110,10,10,ink)+oval(79,106,2.7,2.7,'white'))
  const tinySmile=path('M91 130C91 142 108 142 110 129C112 142 129 142 129 130','none',4.2)
  const expressionArt=cute?mirror(roundEye)+tinySmile:pout?camelFace():eyes+mouth
  const portrait=ears+face+expressionArt+top+(cactus?mirror(tear):'')
  const head=group('head',pout?`<g transform="translate(0 -2) rotate(${extra?-13:-8} 110 115)">${portrait}</g>`:portrait)
  const art=(camel?pack:'')+(fish?mirror(fin):'')+(mermaid?tail:body)+accessories
    +group('wave',sleeve)+(pirate?'':`<g transform="translate(220 0) scale(-1 1)">${sleeve}</g>`)
    +head+(pirate?bottle:'')+group('sparkles',star(24,166,10)+star(196,156,8))
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 220 280" preserveAspectRatio="xMidYMax meet" stroke="${ink}" stroke-linejoin="round" stroke-linecap="round">${animated?art:art.replace(/<g class="sparkles">.*/, '')}</svg>`
}
