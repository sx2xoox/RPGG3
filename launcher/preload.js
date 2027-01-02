'use strict';
const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('rift', {
  start: () => ipcRenderer.invoke('start'),
  news: () => ipcRenderer.invoke('news'),
  server: () => ipcRenderer.invoke('server'),
  play: () => ipcRenderer.invoke('play'),
  check: () => ipcRenderer.invoke('check'),
  save: (s) => ipcRenderer.invoke('save', s),
  folder: () => ipcRenderer.invoke('folder'),
  link: (name) => ipcRenderer.invoke('link', name),
  window: (what) => ipcRenderer.invoke('window', what),
  onState: (f) => ipcRenderer.on('state', (_e, s) => f(s)),
});
