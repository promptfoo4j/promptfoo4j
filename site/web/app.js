import './app.css';
import hljs from 'highlight.js/lib/core';
import bash from 'highlight.js/lib/languages/bash';
import java from 'highlight.js/lib/languages/java';
import json from 'highlight.js/lib/languages/json';
import kotlin from 'highlight.js/lib/languages/kotlin';
import properties from 'highlight.js/lib/languages/properties';
import xml from 'highlight.js/lib/languages/xml';
import yaml from 'highlight.js/lib/languages/yaml';

Object.entries({ shell: bash, java, json, kotlin, properties, xml, yaml })
  .forEach(([name, language]) => hljs.registerLanguage(name, language));

const root = document.documentElement;
root.classList.add('js');

function setUpContents() {
  const toggle = document.querySelector('.contents-toggle');
  const contents = document.querySelector('.contents');
  const setOpen = (open) => {
    contents.classList.toggle('open', open);
    toggle.setAttribute('aria-expanded', String(open));
  };
  const current = contents.querySelector('[aria-current]');
  if (current) contents.scrollTop = current.offsetTop - contents.offsetTop - contents.clientHeight / 2;

  // The list always ends at the lower edge of the window, also while the cover scrolls away.
  const cover = document.querySelector('.cover');
  const fit = () => contents.style.setProperty('--visible-cover', `${Math.max(0, cover.getBoundingClientRect().bottom)}px`);
  addEventListener('scroll', fit, { passive: true });
  addEventListener('resize', fit);
  fit();

  toggle.addEventListener('click', () => setOpen(!contents.classList.contains('open')));
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && contents.classList.contains('open')) {
      setOpen(false);
      toggle.focus();
    }
  });
}

function setUpListing(code) {
  const language = code.className.match(/language-(\w+)/)?.[1];
  if (language && hljs.getLanguage(language)) hljs.highlightElement(code);

  const pre = code.parentElement;
  const listing = document.createElement('div');
  listing.className = 'listing';
  pre.replaceWith(listing);
  listing.append(pre);
  if (pre.scrollWidth > pre.clientWidth) pre.tabIndex = 0;

  if (language === 'text' || !navigator.clipboard) return;
  const copy = document.createElement('button');
  copy.type = 'button';
  copy.className = 'copy';
  copy.textContent = 'Copy';
  copy.addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(code.textContent);
      copy.textContent = 'Copied';
    } catch {
      copy.textContent = 'Copy failed';
    }
    setTimeout(() => { copy.textContent = 'Copy'; }, 2000);
  });
  listing.append(copy);
}

function setUpTable(table) {
  const frame = document.createElement('div');
  frame.className = 'table';
  table.replaceWith(frame);
  frame.append(table);

  // Narrow screens stack the cells, which removes the table semantics unless the roles are explicit.
  const roles = { table: 'table', thead: 'rowgroup', tbody: 'rowgroup', tr: 'row', th: 'columnheader', td: 'cell' };
  [table, ...table.querySelectorAll('*')].forEach((element) => {
    const role = roles[element.localName];
    if (role) element.setAttribute('role', role);
  });
  const labels = [...table.querySelectorAll('th')].map((header) => header.textContent);
  if (labels.length > 2) {
    table.querySelectorAll('tbody tr').forEach((row) => [...row.cells].slice(1).forEach((cell, index) => {
      if (labels[index + 1] !== 'Description') cell.dataset.label = labels[index + 1];
    }));
  }
  if (frame.scrollWidth > frame.clientWidth) {
    frame.tabIndex = 0;
    frame.setAttribute('role', 'region');
    frame.setAttribute('aria-label', 'Table');
  }
}

function setUpMargin() {
  const links = new Map([...document.querySelectorAll('.margin a')]
    .map((link) => [decodeURIComponent(link.hash.slice(1)), link]));
  const headings = [...links.keys()].map((id) => document.getElementById(id)).filter(Boolean);
  if (!headings.length) return;
  const update = () => {
    const reached = headings.filter((heading) => heading.getBoundingClientRect().top < 120).pop();
    links.forEach((link, id) => {
      if (id === reached?.id) link.setAttribute('aria-current', 'true');
      else link.removeAttribute('aria-current');
    });
  };
  addEventListener('scroll', () => requestAnimationFrame(update), { passive: true });
  update();
}

async function countStars() {
  const key = 'github-stars';
  const saved = JSON.parse(localStorage.getItem(key));
  if (saved && Date.now() - saved.time < 60 * 60 * 1000) return saved.count;
  const response = await fetch('https://api.github.com/repos/promptfoo4j/promptfoo4j');
  if (!response.ok) return saved?.count;
  const count = (await response.json()).stargazers_count;
  localStorage.setItem(key, JSON.stringify({ count, time: Date.now() }));
  return count;
}

async function setUpStars() {
  // Without the count, the link to the repository still works.
  const count = await countStars().catch(() => undefined);
  if (!Number.isInteger(count)) return;
  const link = document.querySelector('.repository');
  const stars = link.querySelector('.stars');
  stars.lastElementChild.textContent = new Intl.NumberFormat('en', { notation: 'compact' }).format(count);
  stars.hidden = false;
  link.setAttribute('aria-label', `promptfoo4j on GitHub, ${count} ${count === 1 ? 'star' : 'stars'}`);
}

setUpContents();
setUpStars();
document.querySelectorAll('.file').forEach((file) => {
  file.replaceChildren(...file.textContent.split(/(?<=\/)/).flatMap((part) => [part, document.createElement('wbr')]));
});
document.querySelectorAll('pre > code').forEach(setUpListing);
document.querySelectorAll('.text table').forEach(setUpTable);
setUpMargin();
