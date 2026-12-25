(() => {
  'use strict';

  const report = JSON.parse(document.getElementById('data').textContent);
  // Only the full name of a test method, such as com.example.SummarizerTest#summarizes, has a package.
  const [, packageName, title] = /^((?:[\p{L}_][\p{L}\p{N}_]*\.)*[\p{L}_][\p{L}\p{N}_]*)\.([\p{L}_$][\p{L}\p{N}_$]*#.+)$/u.exec(report.name)
    || [null, null, report.name];
  const matrix = document.getElementById('matrix');
  const details = document.getElementById('details');
  const header = document.getElementById('header');

  const STATUS = {
    PASSED: { icon: 'passed', label: 'Passed', ink: 'text-success' },
    FAILED: { icon: 'failed', label: 'Failed', ink: 'text-fail' },
    ERROR: { icon: 'error', label: 'Error', ink: 'text-error' },
    NOT_RUN: { icon: 'notRun', label: 'Not run', ink: 'text-soft' },
  };

  const isWide = matchMedia('(min-width: 64rem)');

  let filter = 'ALL';
  let selected = null;

  // Text always becomes a text node, so nothing in an output is interpreted as HTML.
  function h(tag, props, ...children) {
    const node = document.createElement(tag);
    for (const [name, value] of Object.entries(props || {})) {
      if (value === undefined || value === null || value === false) continue;
      if (name.startsWith('on')) node.addEventListener(name.slice(2), value);
      else if (name === 'class') node.className = value;
      else node.setAttribute(name, value === true ? '' : value);
    }
    node.append(...children.flat(Infinity).filter((child) => child !== null && child !== undefined));
    return node;
  }

  function icon(status) {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'size-4 shrink-0 fill-none stroke-current stroke-2 ' + STATUS[status].ink);
    svg.setAttribute('aria-hidden', 'true');
    const use = document.createElementNS('http://www.w3.org/2000/svg', 'use');
    use.setAttribute('href', '#' + STATUS[status].icon);
    svg.append(use);
    return svg;
  }

  const isMissing = (value) => value === undefined || value === null;
  const score = (value) => value.toFixed(2);
  const text = (value) => (typeof value === 'string' ? value : JSON.stringify(value));

  function money(value) {
    if (isMissing(value)) return 'Not reported';
    if (value === 0) return '$0';
    if (value < 0.000001) return '< $0.000001';
    const digits = value >= 1 ? 2 : Math.min(6, 2 - Math.floor(Math.log10(value)));
    return '$' + value.toFixed(digits);
  }

  function time(ms) {
    if (isMissing(ms)) return 'No data';
    if (ms < 1) return '< 1 ms';
    return ms < 1000 ? Math.round(ms) + ' ms' : (ms / 1000).toFixed(ms < 10000 ? 2 : 1) + ' s';
  }

  function statusOf(cell) {
    const all = cell.runs.map((run) => run.status);
    return ['ERROR', 'FAILED', 'PASSED'].find((status) => all.includes(status)) || 'NOT_RUN';
  }

  function firstFailure(checks) {
    for (const check of checks || []) {
      if (!check.passed) return firstFailure(check.children) || check;
    }
    return null;
  }

  function summary(cell, status) {
    const run = cell.runs.find((candidate) => candidate.status === status);
    if (status === 'ERROR') return run.error;
    if (status === 'FAILED') {
      const failure = firstFailure(run.assertions);
      return failure ? failure.reason : run.reason;
    }
    return status === 'PASSED' ? run.output || 'Empty output' : '';
  }

  function result(cell, status) {
    if (cell.runs.length > 1 && status !== 'NOT_RUN') {
      const passed = cell.runs.filter((run) => run.status === 'PASSED').length;
      return passed + '/' + cell.runs.length + ' runs';
    }
    return status === 'PASSED' || status === 'FAILED' ? score(cell.runs[0].score) : STATUS[status].label;
  }

  function vars(row) {
    return Object.entries(row.vars).map(([name, value]) => name + ': ' + text(value)).join(', ');
  }

  const rowTitle = (row) => row.description || vars(row) || 'No variables';

  function renderHeader() {
    const runs = report.rows.flatMap((row) => row.cells.flatMap((cell) => cell.runs));
    const count = (status) => runs.filter((run) => run.status === status).length;
    const date = new Date(report.generatedAt);
    const option = (value, label, total) =>
      h('label', {
        class: 'flex items-center gap-1.5 rounded px-2.5 py-1.5 pointer-coarse:min-h-11 has-checked:bg-surface has-checked:font-semibold has-checked:shadow-sm '
          + 'has-focus-visible:outline-2 has-focus-visible:outline-mark '
          + (total ? 'cursor-pointer hover:text-ink' : 'opacity-60'),
      },
      h('input', {
        type: 'radio', name: 'filter', value, class: 'sr-only', checked: value === filter, disabled: !total,
        onchange: () => show(value),
      }),
      value === 'ALL' ? null : icon(value),
      label, h('span', { class: 'tabular-nums' }, String(total)));

    header.replaceChildren(
      h('div', { class: 'min-w-0' },
        packageName ? h('p', { class: 'text-soft wrap-anywhere' }, packageName) : null,
        h('h1', { class: 'text-xl font-semibold text-balance wrap-anywhere' }, title),
        h('p', { class: 'text-soft' },
          count('PASSED') + ' of ' + (runs.length - count('NOT_RUN')) + ' passed'
            + (count('NOT_RUN') ? ', ' + count('NOT_RUN') + ' not run' : '') + '. ',
          h('time', { datetime: report.generatedAt }, date.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })))),
      h('fieldset', { class: 'flex rounded-md bg-hover p-0.5 text-soft' },
        h('legend', { class: 'sr-only' }, 'Show test cases'),
        option('ALL', 'All', runs.length),
        option('FAILED', 'Failed', count('FAILED')),
        option('ERROR', 'Errors', count('ERROR'))));
  }

  const ROW_HEAD = 'sticky left-0 z-10 w-40 min-w-40 max-w-40 border-r border-line bg-surface px-4 text-left align-top sm:w-72 sm:min-w-72 sm:max-w-72 sm:px-6';

  function metricRow(label, value, format, best, note) {
    const values = report.columns.map(value).filter((item) => !isMissing(item));
    const isUseful = values.length > 1 && new Set(values.map(format)).size > 1;
    const top = isUseful ? format(best(...values)) : null;
    return h('tr', {},
      h('th', { scope: 'row', class: ROW_HEAD + ' py-1 font-normal text-soft' }, label),
      report.columns.map((column) => {
        const shown = format(value(column));
        return h('td', { class: 'px-3 py-1 tabular-nums ' + (shown === top ? 'font-semibold' : 'text-soft') },
          shown, note && note(column) ? h('span', { class: 'ml-1.5 font-normal text-soft' }, note(column)) : null,
          shown === top ? h('span', { class: 'ml-1.5 text-xs font-normal text-mark' }, 'best') : null);
      }));
  }

  function cellButton(row, cell, rowIndex) {
    const status = statusOf(cell);
    const tint = { FAILED: ' bg-fail-tint', ERROR: ' bg-error-tint' }[status] || ' hover:bg-hover';
    return h('button', {
      type: 'button', tabindex: '-1', 'data-row': rowIndex, 'data-column': cell.column,
      class: 'flex h-full w-full flex-col gap-1 rounded px-2.5 py-2 text-left -outline-offset-2 '
        + 'hover:ring-1 hover:ring-line aria-pressed:ring-2 aria-pressed:ring-mark' + tint,
      'aria-pressed': 'false',
      onclick: () => select(rowIndex, cell.column, true),
      onkeydown: moveFrom,
      onfocus: (event) => makeReachable(event.currentTarget),
    },
    h('span', { class: 'flex items-center gap-1.5 font-semibold tabular-nums' },
      icon(status), h('span', { class: 'sr-only' }, STATUS[status].label), result(cell, status)),
    h('span', { class: 'line-clamp-2 text-soft wrap-anywhere' }, summary(cell, status).slice(0, 240)));
  }

  function renderMatrix() {
    const rows = report.rows.map((row, index) => ({ row, index }))
      .filter(({ row }) => filter === 'ALL' || row.cells.some((cell) => cell.runs.some((run) => run.status === filter)));

    matrix.replaceChildren(h('table', { class: 'w-full border-separate border-spacing-0' },
      h('caption', { class: 'sr-only' }, 'Results by test case, provider and prompt'),
      h('thead', { class: 'sticky top-0 z-20' }, h('tr', {},
        h('th', { scope: 'col', class: ROW_HEAD + ' border-b py-3 font-semibold align-bottom' }, 'Test case'),
        report.columns.map((column) => h('th', {
          scope: 'col', title: column.providerId, class: 'min-w-52 border-b border-line bg-surface px-3 py-3 text-left align-bottom',
        },
        h('span', { class: 'block font-semibold wrap-anywhere' }, column.provider),
        h('span', { class: 'line-clamp-2 font-normal text-soft wrap-anywhere' }, column.prompt))))),
      h('tbody', { class: '[&>tr:first-child>*]:pt-3 [&>tr:last-child>*]:border-b [&>tr:last-child>*]:border-line [&>tr:last-child>*]:pb-3' },
        metricRow('Passed', (column) => column.total ? column.passed / column.total : null,
          (value) => isMissing(value) ? 'Not run' : Math.round(value * 100) + '%', Math.max,
          (column) => column.total ? column.passed + '/' + column.total : null),
        metricRow('Average score', (column) => column.averageScore, (value) => isMissing(value) ? 'No data' : score(value), Math.max),
        metricRow('Average cost', (column) => column.averageCost, money, Math.min),
        metricRow('Average latency', (column) => column.averageLatencyMs, time, Math.min)),
      h('tbody', {}, rows.map(({ row, index }) => h('tr', {},
        h('th', { scope: 'row', class: ROW_HEAD + ' border-b py-3 font-normal' },
          h('span', { class: 'line-clamp-3 font-semibold wrap-anywhere' }, rowTitle(row)),
          row.description && vars(row)
            ? h('span', { class: 'mt-0.5 line-clamp-2 text-soft wrap-anywhere' }, vars(row)) : null),
        report.columns.map((column, columnIndex) => {
          const cell = row.cells.find((candidate) => candidate.column === columnIndex);
          return h('td', { class: 'h-px border-b border-line p-1 align-top' },
            cell ? cellButton(row, cell, index)
              : h('span', { class: 'block px-2.5 py-2 text-soft' }, 'Not in this case'));
        }))))));
    const first = matrix.querySelector('button');
    if (first) first.tabIndex = 0;
    markSelected();
  }

  function show(status) {
    filter = status;
    renderMatrix();
    if (selected && !buttonOf(selected)) hideDetails();
  }

  function makeReachable(button) {
    matrix.querySelectorAll('button[tabindex="0"]').forEach((other) => { other.tabIndex = -1; });
    button.tabIndex = 0;
  }

  function moveFrom(event) {
    const { key, currentTarget: from } = event;
    const step = { ArrowUp: -1, ArrowLeft: -1, ArrowDown: 1, ArrowRight: 1 }[key];
    if (!step || event.altKey || event.ctrlKey || event.metaKey) return;
    event.preventDefault();
    const line = [...matrix.querySelectorAll('button')].filter((button) =>
      key === 'ArrowUp' || key === 'ArrowDown'
        ? button.dataset.column === from.dataset.column : button.dataset.row === from.dataset.row);
    const target = line[line.indexOf(from) + step];
    if (!target) return;
    target.focus({ preventScroll: true });
    reveal(target);
    if (selected) select(Number(target.dataset.row), Number(target.dataset.column), false);
  }

  // The sticky header and first column would cover a cell scrolled to the edge.
  function reveal(button) {
    const cell = button.getBoundingClientRect();
    const area = matrix.getBoundingClientRect();
    const corner = matrix.querySelector('thead th').getBoundingClientRect();
    const gap = 8;
    if (cell.top < corner.bottom) matrix.scrollTop -= corner.bottom - cell.top + gap;
    else if (cell.bottom > area.bottom) matrix.scrollTop += cell.bottom - area.bottom + gap;
    if (cell.left < corner.right) matrix.scrollLeft -= corner.right - cell.left + gap;
    else if (cell.right > area.right) matrix.scrollLeft += cell.right - area.right + gap;
  }

  function buttonOf(position) {
    return matrix.querySelector('button[data-row="' + position.row + '"][data-column="' + position.column + '"]');
  }

  function markSelected() {
    matrix.querySelectorAll('button[aria-pressed="true"]').forEach((button) => button.setAttribute('aria-pressed', 'false'));
    const button = selected && buttonOf(selected);
    if (button) button.setAttribute('aria-pressed', 'true');
  }

  function select(row, column, moveFocus) {
    const cell = report.rows[row] && report.rows[row].cells.find((candidate) => candidate.column === column);
    if (!cell) return;
    const status = statusOf(cell);
    selected = { row, column };
    renderDetails(cell, Math.max(0, cell.runs.findIndex((run) => run.status === status)));
    details.hidden = false;
    details.scrollTop = 0;
    blockCovered();
    markSelected();
    const button = buttonOf(selected);
    if (button) { makeReachable(button); reveal(button); }
    history.replaceState(null, '', '#case-' + (row + 1) + '-' + (column + 1));
    if (moveFocus && !isWide.matches) details.focus();
  }

  function close() {
    if (!selected) return;
    const button = buttonOf(selected);
    hideDetails();
    button.focus();
  }

  function hideDetails() {
    selected = null;
    details.hidden = true;
    blockCovered();
    markSelected();
    history.replaceState(null, '', location.pathname + location.search);
  }

  // On a narrow screen the details cover the page, and the focus must not go behind them.
  function blockCovered() {
    const isCovered = !details.hidden && !isWide.matches;
    header.inert = isCovered;
    matrix.inert = isCovered;
  }

  function section(title, ...content) {
    return h('section', { class: 'mt-6' }, h('h3', { class: 'mb-1.5 font-semibold' }, title), content);
  }

  function block(content) {
    return h('pre', { class: 'rounded bg-panel px-3 py-2.5 font-mono text-[0.8125rem] leading-relaxed whitespace-pre-wrap wrap-anywhere' }, content);
  }

  function prompt(content) {
    let messages;
    try { messages = JSON.parse(content); } catch { return block(content); }
    if (!Array.isArray(messages) || !messages.length || !messages.every((message) => message && message.role && typeof message.content === 'string')) {
      return block(content);
    }
    return h('div', { class: 'space-y-2' }, messages.map((message) =>
      h('div', {}, h('p', { class: 'mb-1 text-soft' }, String(message.role)), block(message.content))));
  }

  function check(item) {
    const status = item.passed ? 'PASSED' : 'FAILED';
    const note = [item.metric, item.weight !== 1 ? 'weight ' + item.weight : null].filter(Boolean).join(', ');
    const showsReason = item.reason && item.reason !== 'Assertion passed' && item.reason !== 'All assertions passed';
    return h('li', { class: 'flex gap-2 py-2' },
      h('span', { class: 'mt-0.5' }, icon(status), h('span', { class: 'sr-only' }, STATUS[status].label)),
      h('div', { class: 'min-w-0 flex-1' },
        h('div', { class: 'flex items-baseline justify-between gap-3' },
          h('p', { class: 'min-w-0 wrap-anywhere' },
            h('span', { class: 'font-semibold' }, item.type), note ? h('span', { class: 'text-soft' }, ' (' + note + ')') : null),
          h('span', { class: 'tabular-nums' }, Number.isInteger(item.score) ? String(item.score) : score(item.score))),
        item.expected ? h('p', { class: 'font-mono text-[0.8125rem] whitespace-pre-wrap wrap-anywhere' }, item.expected) : null,
        showsReason ? h('p', { class: 'wrap-anywhere ' + (item.passed ? 'text-soft' : 'text-fail') }, item.reason) : null,
        item.children ? h('ul', { class: 'mt-1 divide-y divide-line' }, item.children.map(check)) : null));
  }

  function renderDetails(cell, runIndex) {
    const row = report.rows[selected.row];
    const column = report.columns[selected.column];
    const run = cell.runs[runIndex];
    const facts = [
      isMissing(run.score) ? null : 'Score ' + score(run.score),
      isMissing(run.latencyMs) ? null : time(run.latencyMs),
      isMissing(run.cost) ? null : money(run.cost),
    ].filter(Boolean);
    const variables = Object.entries(row.vars);

    details.replaceChildren(
      h('div', { class: 'sticky top-0 flex items-start justify-between gap-4 border-b border-line bg-surface px-4 py-3 sm:px-6' },
        h('div', { class: 'min-w-0' },
          h('h2', { class: 'line-clamp-2 text-lg font-semibold text-balance wrap-anywhere' }, rowTitle(row)),
          h('p', { class: 'line-clamp-2 text-soft wrap-anywhere' }, column.provider + ', ' + column.prompt)),
        h('button', { type: 'button', class: 'shrink-0 rounded border border-line px-2.5 py-1 pointer-coarse:min-h-11 hover:bg-hover', onclick: close }, 'Close')),
      h('div', { class: 'px-4 pt-4 pb-10 sm:px-6' },
        cell.runs.length > 1
          ? h('div', { class: 'mb-4 flex flex-wrap gap-1.5', role: 'group', 'aria-label': 'Runs' }, cell.runs.map((other, index) =>
            h('button', {
              type: 'button', 'aria-pressed': String(index === runIndex),
              class: 'flex items-center gap-1 rounded border border-line px-2 py-1 pointer-coarse:min-h-11 hover:bg-hover aria-pressed:border-mark aria-pressed:font-semibold',
              onclick: () => {
                renderDetails(cell, index);
                details.querySelectorAll('[role="group"] button')[index].focus();
              },
            }, icon(other.status), 'Run ' + (index + 1))))
          : null,
        h('p', { class: 'flex flex-wrap items-center gap-x-4 gap-y-1 tabular-nums' },
          h('span', { class: 'flex items-center gap-1.5 font-semibold ' + STATUS[run.status].ink }, icon(run.status), STATUS[run.status].label),
          facts.map((fact) => h('span', {}, fact))),
        run.status === 'NOT_RUN' ? h('p', { class: 'mt-3 text-soft' }, 'This combination was skipped or was not part of the last run.') : null,
        run.error ? section('What went wrong', block(run.error)) : null,
        run.assertions
          ? section('Assertions', run.assertions.length
            ? h('ul', { class: 'divide-y divide-line' }, run.assertions.map(check))
            : h('p', { class: 'text-soft' }, 'This test case has no assertions.'),
          run.status === 'FAILED' && run.assertions.every((item) => item.reason !== run.reason) ? h('p', { class: 'mt-1 text-fail' }, run.reason) : null)
          : null,
        isMissing(run.output) ? null : section('Output', run.output ? block(run.output) : h('p', { class: 'text-soft' }, 'Empty output')),
        isMissing(run.prompt) ? null : section('Prompt', prompt(run.prompt)),
        variables.length
          ? section('Variables', h('dl', { class: 'space-y-2' }, variables.map(([name, value]) =>
            h('div', {}, h('dt', { class: 'mb-1 text-soft' }, name), h('dd', {}, block(typeof value === 'string' ? value : JSON.stringify(value, null, 2)))))))
          : null));
  }

  function openFromAddress() {
    const match = /^#case-(\d+)-(\d+)$/.exec(location.hash);
    if (match) select(match[1] - 1, match[2] - 1, false);
  }

  document.title = title + ' · promptfoo4j';
  document.addEventListener('keydown', (event) => { if (event.key === 'Escape') close(); });
  isWide.addEventListener('change', blockCovered);
  window.addEventListener('hashchange', openFromAddress);
  renderHeader();
  renderMatrix();
  openFromAddress();
})();
