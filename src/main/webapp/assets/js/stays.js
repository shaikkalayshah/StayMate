document.addEventListener('DOMContentLoaded',()=>{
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
    if(form.elements.op && form.elements.op.value==='transfer')form.elements.bed.onchange=()=>{
      const selected=form.elements.bed.selectedOptions[0];
      if(selected.dataset.rent) form.elements.rent.value=selected.dataset.rent;
    };
  }
});

document.addEventListener('click',event=>{
  const button=event.target.closest('button.print');
  if(!button)return;
  const original=button.closest('.tile').querySelector('.paper');
  if(!original)return;
  const paper=original.cloneNode(true);
  paper.querySelectorAll('details').forEach(item=>item.open=true);
  paper.classList.add('paperPrint');
  document.body.appendChild(paper);
  document.body.classList.add('printing');
  window.print();
});
window.addEventListener('afterprint',()=>{
  const printedCopy = document.querySelector('.paperPrint');
  if(printedCopy) printedCopy.remove();
  document.body.classList.remove('printing');
});

const navigation=document.querySelector('.shell aside');
if(navigation){
  const toggle=document.createElement('button');
  const activeLink = navigation.querySelector('.on');
  const section = (activeLink && activeLink.textContent) || 'Workspace';
  if(activeLink) activeLink.setAttribute('aria-current','page');
  navigation.id='workspace-links';
  navigation.classList.add('collapsible');
  toggle.type='button';
  toggle.className='navToggle';
  toggle.setAttribute('aria-controls',navigation.id);
  const show=open=>{
    navigation.classList.toggle('opened',open);
    toggle.setAttribute('aria-expanded',String(open));
    toggle.textContent=(open?'Close menu  −  ':'Menu  +  ')+'   /   '+section;
  };
  show(false);
  toggle.onclick=()=>show(!navigation.classList.contains('opened'));
  navigation.before(toggle);
  navigation.onkeydown=event=>{
    if(event.key==='Escape'){show(false);toggle.focus();}
  };
}
