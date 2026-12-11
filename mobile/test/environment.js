const { TestEnvironment } = require("jest-expo/src/preset/nativeEnvironment");

module.exports = class NodeFetchEnvironment extends TestEnvironment {
  constructor(config, context) {
    super(config, context);
    const { fetch, Request, Response, Headers } = this.global;
    this.global.nodeFetch = { fetch, Request, Response, Headers };
  }
};
