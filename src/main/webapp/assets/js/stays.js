document.addEventListener('DOMContentLoaded',()=>{
  const graph=document.getElementById('occupancy');
  if(graph && window.Chart) new Chart(graph,{type:'doughnut',data:{
    labels:['Occupied','Available','Reserved','Maintenance'],
    datasets:[{data:graph.dataset.values.split(',').map(Number),backgroundColor:['#EA580C','#27272A','#FDBA74','#E4E4E7'],borderWidth:3}]},
    options:{cutout:'72%',animation:false,plugins:{legend:{display:false}}}});
  for(const button of document.querySelectorAll('[data-page]')) button.onclick=()=>{
    const url=new URL(location.href);
    url.searchParams.set('page',button.dataset.page);
    location.assign(url);
  };
  for(const form of document.querySelectorAll('form.action')){
    form.addEventListener('submit',event=>{
      if(form.dataset.confirm && !window.confirm(form.dataset.confirm)) event.preventDefault();
    });
    const out=form.querySelector('output[data-held]');
    if(out) form.addEventListener('input',()=>{
      const paise=x=>Math.round(Number(x)*100);
      const left=paise(out.dataset.held)-paise(form.elements.deduction.value)-paise(form.elements.refund.value);
      out.textContent=left<0?'Settlement exceeds the held deposit':'Refund pending ₹'+(left/100).toFixed(2);
    });
    if(form.elements.op.value==='transfer')form.elements.bed.onchange=()=>{
      const selected=form.elements.bed.selectedOptions[0];
      if(selected.dataset.rent) form.elements.rent.value=selected.dataset.rent;
    };
  }
});
