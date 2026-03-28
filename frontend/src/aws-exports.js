export const awsExports = {
  // REQUIRED: Amazon Location Service Region
  region: 'eu-north-1',

  geo: {
    AmazonLocationService: {
      maps: {
        items: {
          'RideFlowMap': {
            style: 'VectorEsriDarkGrayCanvas'
          }
        },
        default: 'RideFlowMap',
      },
      search_indices: {
        items: [
          'RideFlowPlaceIndex'
        ],
        default: 'RideFlowPlaceIndex',
      },
      region: 'eu-north-1',
    }
  },

  // Custom metadata for our Route Calculator (used directly by @aws-sdk/client-location)
  custom: {
    routeCalculator: 'RideFlowCalculator'
  },

  // REQUIRED: Amazon Cognito Identity Pool ID for Unauthenticated Access
  Auth: {
    identityPoolId: 'eu-north-1:364960d2-0914-4547-b06c-863f90e0b61b',
    region: 'eu-north-1',
  }
};
