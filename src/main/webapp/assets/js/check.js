const badge = document.getElementById('bootstrap');
if (badge) {
  const loaded = getComputedStyle(document.documentElement).getPropertyValue('--bs-body-font-size').trim();
  badge.textContent = loaded ? 'Loaded' : 'Missing';
  badge.classList.remove('pending');
  if (!loaded) badge.classList.add('failed');
}
