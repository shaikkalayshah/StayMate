(function () {
  'use strict';
  var button = document.getElementById('print-receipt');
  if (!button || typeof window.print !== 'function') return;
  function printReceipt() {
    window.print();
  }
  button.hidden = false;
  button.addEventListener('click', printReceipt);
  window.addEventListener('load', printReceipt, { once: true });
}());
