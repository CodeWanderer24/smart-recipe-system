const fs = require('fs');
const path = require('path');
const tabbarPath = path.join(__dirname, 'static', 'tabbar');

if(!fs.existsSync(tabbarPath)) fs.mkdirSync(tabbarPath, {recursive: true});

const gray = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAABQAAAAUCAYAAACNiR0NAAAAKElEQVR42mM48P///yEYNWgUDBMDCgAEMBIMozFoNMxgMGA0nAxMAACvQz//7/ZkUAAAAABJRU5ErkJggg==', 'base64');
const orange = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAABQAAAAUCAYAAACNiR0NAAAAKElEQVR42mP8z8AwjwENAIWGBmDUoFEwTAwoABDASDCMxqDRMIPBwBfA5P/N4y7DAAAAAElFTkSuQmCC', 'base64');

['home', 'family', 'list', 'mine'].forEach(name => {
    fs.writeFileSync(path.join(tabbarPath, name + '.png'), gray);
    fs.writeFileSync(path.join(tabbarPath, name + '_active.png'), orange);
});
console.log('done');
