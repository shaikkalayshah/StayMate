(function(){
  'use strict';
  const getAll = (selector, scope) => Array.from((scope || document).querySelectorAll(selector));
  const currency = new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'});
  getAll('[data-inr]').forEach(el => { el.textContent = currency.format(Number(el.dataset.inr)); });
  getAll('.summaryTiles strong,.taskRow b,.values td').forEach(function(el){
    if(/^₹-?[0-9.]+$/.test(el.textContent))el.textContent=currency.format(Number(el.textContent.slice(1)));
  });
  getAll('.detailsBoard th').forEach(function(th,i){
    if(th.textContent.indexOf('(INR)')===-1)return;
    th.classList.add('amount');
    getAll('.detailsBoard tbody tr').forEach(function(tr){
      const cell=tr.cells[i];
      cell.textContent=currency.format(Number(cell.textContent));
      cell.classList.add('amount');
    });
  });
  getAll('.activity .pill,.issueBars span').forEach(function(el){
    el.textContent=el.textContent.toLowerCase().replace(/_/g,' ');
  });
  const paths = {
    overview:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
    reports:'M3 3v18h18M8 16v-4m5 4V6m5 10V9',
    rooms:'M2 19v-9m20 9v-6a3 3 0 0 0-3-3H9v6m-7 0h20M4 12h3v-2H4z',
    requests:'M8 5H5v16h14V5h-3M8 3h8v4H8zM8 12h8m-8 4h5',
    residents:'M15 21v-2a6 5 0 0 0-12 0v2M13 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0M16 4q6 3 0 7m1 4q5 1 4 6',
    departures:'M11 3H4v18h7m-2-9h12m-4-4 4 4-4 4',
    settings:'M3 7h6m4 0h8M3 17h10m4 0h4M13 7a2 2 0 1 1-4 0 2 2 0 1 1 4 0m4 10a2 2 0 1 1-4 0 2 2 0 1 1 4 0',
    rent:'M5 3h14v18l-3-2-4 2-4-2-3 2V3zm4 4h6m-6 4h6m-6 4h3',
    payments:'M3 5h18v14H3zM3 10h18M7 15h3',
    deposits:'M3 5h18v14H3zM21 9h-7v6h7M6 5l11-3v3',
    expenses:'M3 17l6-7 4 3 7-8m-6 0h6v6M3 21h18',
    complaints:'M3 4h18v13H9l-6 4zM12 8v2m0 3v.1',
    menu:'M4 3v6q3 4 6 0V3M7 3v18m12 0V3q-5 3-4 10h4',
    absences:'M3 5h18v16H3zM3 10h18M8 3v5m8-5v5m-8 7 3 2 5-4',
    visits:'M4 21v-1a5 5 0 0 1 10 0v1m-1-13a4 4 0 1 1-8 0 4 4 0 1 1 8 0M19 7v6m-3-3h6',
    notices:'M3 9v6h6l11 4V5L9 9H3zm6 0v6m-4 0 2 6h3l-2-6',
    policy:'M3 12a9 9 0 1 0 18 0 9 9 0 1 0-18 0m9-5v5l3 2',
    income:'M5 18 19 4M5 7v11h11',expense:'M5 18 19 4M8 4h11v11',new:'M12 4v16M4 12h16'
  };
  paths.trend=paths.expenses;paths.stay=paths.rooms;paths.inbox=paths.notices;paths.account=paths.settings;
  getAll('aside a,[data-icon]').forEach(function(el){
    const kind=el.dataset.icon || new URL(el.href).searchParams.get('tab');
    if(!paths[kind])return;
    const svg=document.createElementNS('http://www.w3.org/2000/svg','svg');
    const path=document.createElementNS(svg.namespaceURI,'path');
    svg.setAttribute('viewBox','0 0 24 24');svg.setAttribute('aria-hidden','true');
    path.setAttribute('d',paths[kind]);svg.appendChild(path);el.prepend(svg);
  });
  function openSection(){
    const key=location.hash.slice(1);
    if(['add-room','new-notice','generate-rent'].indexOf(key)===-1)return;
    const node=document.getElementById(key);
    if(node)node.open=true;
  }
  openSection();window.addEventListener('hashchange',openSection);
  const print=document.getElementById('reportPrint');
  if(print){print.hidden=false;print.addEventListener('click',()=>window.print());}
  getAll('.issueBars').forEach(function(list){
    const counts=getAll('b',list).map(node=>Number(node.textContent));
    getAll('li',list).forEach(function(item,n){
      const meter=document.createElement('progress');
      meter.max=Math.max.apply(null,counts);
      meter.value=counts[n];meter.setAttribute('aria-hidden','true');
      item.appendChild(meter);
    });
  });
  window.addEventListener('beforeprint',function(){
    getAll('.reports details.values:not([open])').forEach(function(el){el.dataset.closeAfterPrint='1';el.open=true;});
  });
  window.addEventListener('afterprint',function(){
    getAll('[data-close-after-print]').forEach(function(el){el.open=false;delete el.dataset.closeAfterPrint;});
  });
  if(!window.Chart)return;
  const colors=['#EA580C','#27272A','#FDBA74','#D4D4D8'];
  Chart.defaults.font.family='Inter, system-ui, sans-serif';
  Chart.defaults.color='#52525B';
  getAll('[data-chart]').forEach(function(canvas){
    const board=canvas.closest('.board');
    const type=canvas.dataset.chart;
    const rows=getAll('tr[data-income]',board);
    const opts={animation:false,responsive:true,maintainAspectRatio:false};
    if(type==='occupancy'){
      const labels=getAll('li',board).map(li=>li.firstChild.textContent);
      const values=getAll('li b',board).map(el=>Number(el.textContent));
      new Chart(canvas,{type:'doughnut',data:{labels:labels,datasets:[{data:values,backgroundColor:colors,borderWidth:2,hoverOffset:3}]},
          options:Object.assign(opts,{cutout:'74%',plugins:{legend:{display:false}}})});
      return;
    }
    const line=type==='cash' && rows.length>1;
    const series=[];
    function dataset(key,title,color){
      series.push({label:title,data:rows.map(row=>Number(row.dataset[key])),borderColor:color,
        backgroundColor:color,pointRadius:3,pointHoverRadius:5,tension:0,borderRadius:4,borderWidth:line?2.4:0,maxBarThickness:42});
    }
    if(type!=='expenses')dataset('income','Income',colors[0]);
    if(type!=='rent')dataset('spending','Expenses',colors[1]);
    const brief=new Intl.NumberFormat('en-IN',{notation:'compact',maximumFractionDigits:1});
    opts.scales={x:{grid:{display:false},ticks:{maxTicksLimit:7,maxRotation:0}},
      y:{beginAtZero:true,ticks:{maxTicksLimit:5,callback:value=>'₹'+brief.format(value)},grid:{color:'#efefef'},border:{display:false}}};
    opts.interaction={mode:'index',intersect:false};
    opts.plugins={legend:{display:type==='cash',align:'start',position:'bottom',labels:{usePointStyle:true,boxWidth:9,boxHeight:8,padding:14}},
      tooltip:{callbacks:{label:ctx=>ctx.dataset.label+' '+currency.format(ctx.parsed.y)}}};
    new Chart(canvas,{type:line?'line':'bar',data:{labels:rows.map(row=>row.firstElementChild.textContent),datasets:series},options:opts});
    board.querySelector('details').open=false;
  });
})();
